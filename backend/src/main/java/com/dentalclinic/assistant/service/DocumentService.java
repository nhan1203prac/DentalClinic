package com.dentalclinic.assistant.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.dentalclinic.account.repository.AccountRepository;
import com.dentalclinic.assistant.client.GeminiClient;
import com.dentalclinic.assistant.config.DocumentProperties;
import com.dentalclinic.assistant.dto.DocumentDto;
import com.dentalclinic.assistant.entity.Document;
import com.dentalclinic.assistant.entity.DocumentType;
import com.dentalclinic.assistant.ingest.Chunker;
import com.dentalclinic.assistant.ingest.TextExtractor;
import com.dentalclinic.assistant.repository.CitationRepository;
import com.dentalclinic.assistant.repository.DocumentRepository;
import com.dentalclinic.assistant.vector.VectorStore;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.security.UserPrincipal;

// Nạp tài liệu cho trợ lý (requirements 4.2): lưu file, đọc chữ, chia đoạn, tạo embedding, lưu kho vector
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {
    private static final int MAX_NAME = 200;

    // File đã lưu kèm tên gốc để mở lại
    public record StoredFile(Path path, String downloadName, String contentType) {
    }

    private final DocumentRepository documentRepository;
    private final CitationRepository citationRepository;
    private final AccountRepository accountRepository;
    private final TextExtractor textExtractor;
    private final Chunker chunker;
    private final GeminiClient geminiClient;
    private final VectorStore vectorStore;
    private final DocumentProperties properties;

    @Transactional(readOnly = true)
    public List<DocumentDto> list(UserPrincipal user) {
        Set<DocumentType> allowed = DocumentAccess.allowedTypes(user);
        Map<Integer, Integer> counts = chunkCounts();
        return documentRepository.findAll().stream()
                .filter(d -> allowed.contains(d.getDocumentType()))
                .sorted(Comparator.comparing(Document::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(d -> toDto(d, counts == null ? null : counts.getOrDefault(d.getDocumentId(), 0)))
                .toList();
    }

    // Đọc chữ và tạo embedding trước khi ghi gì, để lỗi giữa chừng không để lại dữ liệu dở
    @Transactional
    public DocumentDto upload(MultipartFile file, DocumentType type, String name, UserPrincipal user) {
        if (!DocumentAccess.canManage(user, type)) {
            throw new AppException(ResponseCode.FORBIDDEN, "Bạn không được tải lên loại tài liệu này");
        }
        String extension = extensionOf(file);
        String documentName = nameOf(name, file);
        List<VectorStore.Chunk> chunks = prepare(readBytes(file), file.getOriginalFilename(), documentName, type);

        Document document = new Document();
        document.setAccount(accountRepository.getReferenceById(user.getAccountId()));
        document.setDocumentName(documentName);
        document.setDocumentType(type);
        document.setFilePath("chua-luu");
        documentRepository.saveAndFlush(document);
        Path stored = store(file, document.getDocumentId(), extension);
        document.setFilePath(stored.toString());
        try {
            vectorStore.addAll(withDocumentId(chunks, document.getDocumentId()));
        } catch (RuntimeException e) {
            deleteQuietly(stored);
            throw e;
        }
        return toDto(document, chunks.size());
    }

    // Tải lại file mới cho tài liệu đã có: thay toàn bộ đoạn trong kho vector (requirements 4.2 bước 6)
    @Transactional
    public DocumentDto replace(Integer documentId, MultipartFile file, String name, UserPrincipal user) {
        Document document = findManageable(documentId, user);
        String extension = extensionOf(file);
        String documentName = name == null || name.isBlank() ? document.getDocumentName() : nameOf(name, file);
        List<VectorStore.Chunk> chunks = withDocumentId(
                prepare(readBytes(file), file.getOriginalFilename(), documentName, document.getDocumentType()), documentId);

        Path old = locate(document.getFilePath());
        Path stored = store(file, documentId, extension);
        vectorStore.deleteByDocument(documentId);
        vectorStore.addAll(chunks);
        if (!old.equals(locate(stored.toString()))) {
            deleteQuietly(old);
        }
        document.setFilePath(stored.toString());
        document.setDocumentName(documentName);
        // đánh dấu đã đổi để ngay_cap_nhat được ghi cả khi tên và đường dẫn giữ nguyên
        document.setUpdatedAt(null);
        documentRepository.saveAndFlush(document);
        return toDto(document, chunks.size());
    }

    // Gỡ khỏi tra cứu; tài liệu đã được trích dẫn thì giữ dòng và file để câu trả lời cũ còn mở được nguồn
    @Transactional
    public DocumentDto delete(Integer documentId, UserPrincipal user) {
        Document document = findManageable(documentId, user);
        vectorStore.deleteByDocument(documentId);
        if (citationRepository.existsByDocument_DocumentId(documentId)) {
            return toDto(document, 0);
        }
        documentRepository.delete(document);
        deleteQuietly(locate(document.getFilePath()));
        return toDto(document, 0);
    }

    @Transactional(readOnly = true)
    public StoredFile file(Integer documentId, UserPrincipal user) {
        Document document = documentRepository.findById(documentId)
                .filter(d -> DocumentAccess.allowedTypes(user).contains(d.getDocumentType()))
                .orElseThrow(() -> new AppException(ResponseCode.DOCUMENT_NOT_FOUND));
        Path path = locate(document.getFilePath());
        if (!Files.isRegularFile(path)) {
            throw new AppException(ResponseCode.DOCUMENT_NOT_FOUND, "Không còn file gốc của tài liệu");
        }
        String extension = path.getFileName().toString().endsWith(".pdf") ? ".pdf" : ".docx";
        String contentType = extension.equals(".pdf") ? "application/pdf"
                : "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        return new StoredFile(path, document.getDocumentName() + extension, contentType);
    }

    private List<VectorStore.Chunk> prepare(byte[] content, String fileName, String documentName, DocumentType type) {
        TextExtractor.Extracted extracted = textExtractor.extract(fileName, content);
        // dòng đầu mỗi đoạn dùng tiêu đề trong file (có dấu, đầy đủ), không có thì dùng tên tài liệu
        String title = extracted.title() == null || extracted.title().isBlank() ? documentName : extracted.title();
        List<Chunker.Piece> pieces = chunker.chunk(title, extracted.sections());
        List<float[]> vectors = geminiClient.embedDocuments(pieces.stream().map(Chunker.Piece::text).toList());
        List<VectorStore.Chunk> chunks = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) {
            chunks.add(new VectorStore.Chunk(0, documentName, type.name(), pieces.get(i).location(), pieces.get(i).text(),
                    vectors.get(i)));
        }
        return chunks;
    }

    private static List<VectorStore.Chunk> withDocumentId(List<VectorStore.Chunk> chunks, int documentId) {
        return chunks.stream()
                .map(c -> new VectorStore.Chunk(documentId, c.documentName(), c.documentType(), c.location(), c.content(),
                        c.embedding()))
                .toList();
    }

    private Document findManageable(Integer documentId, UserPrincipal user) {
        Document document = documentRepository.findById(documentId)
                .filter(d -> DocumentAccess.allowedTypes(user).contains(d.getDocumentType()))
                .orElseThrow(() -> new AppException(ResponseCode.DOCUMENT_NOT_FOUND));
        if (!DocumentAccess.canManage(user, document.getDocumentType())) {
            throw new AppException(ResponseCode.FORBIDDEN, "Bạn không được thay đổi tài liệu này");
        }
        return document;
    }

    private Path store(MultipartFile file, int documentId, String extension) {
        try {
            Path dir = storageDir();
            Files.createDirectories(dir);
            String fileName = documentId + extension;
            file.transferTo(dir.resolve(fileName).toAbsolutePath());
            // CSDL giữ đường dẫn theo cấu hình để không phụ thuộc thư mục chạy server
            return Paths.get(properties.getStorageDir()).resolve(fileName);
        } catch (IOException e) {
            throw new AppException(ResponseCode.INTERNAL_ERROR, "Không lưu được file tài liệu");
        }
    }

    // storage-dir là đường dẫn tương đối; chạy server từ thư mục gốc dự án (IDE) thì nó nằm trong backend/
    private Path storageDir() {
        Path dir = Paths.get(properties.getStorageDir());
        if (!dir.isAbsolute() && Files.isDirectory(Paths.get("backend", "src"))) {
            return Paths.get("backend").resolve(dir);
        }
        return dir;
    }

    private Path locate(String storedPath) {
        return storageDir().resolve(Paths.get(storedPath).getFileName());
    }

    private static byte[] readBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ResponseCode.INVALID_DOCUMENT, "Chưa chọn file hoặc file rỗng");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new AppException(ResponseCode.INVALID_DOCUMENT, "Không đọc được file");
        }
    }

    private static String extensionOf(MultipartFile file) {
        String original = file == null || file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (original.endsWith(".pdf")) {
            return ".pdf";
        }
        if (original.endsWith(".docx")) {
            return ".docx";
        }
        throw new AppException(ResponseCode.INVALID_DOCUMENT, "Chỉ nhận file PDF hoặc DOCX");
    }

    // Không nhập tên thì lấy tên file bỏ phần mở rộng
    private static String nameOf(String name, MultipartFile file) {
        String value = name == null || name.isBlank() ? file.getOriginalFilename().replaceAll("\\.(?i)(pdf|docx)$", "") : name;
        value = value.trim();
        return value.length() <= MAX_NAME ? value : value.substring(0, MAX_NAME);
    }

    private Map<Integer, Integer> chunkCounts() {
        try {
            return vectorStore.countByDocument();
        } catch (AppException e) {
            // kho vector tắt thì vẫn liệt kê tài liệu, chỉ không biết số đoạn
            return null;
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Không xóa được file {}", path.getFileName());
        }
    }

    private static DocumentDto toDto(Document d, Integer chunkCount) {
        String fileType = d.getFilePath() != null && d.getFilePath().endsWith(".pdf") ? "pdf" : "docx";
        return new DocumentDto(d.getDocumentId(), d.getDocumentName(), d.getDocumentType().name(), fileType,
                d.getAccount().getUsername(), d.getCreatedAt(), d.getUpdatedAt(), chunkCount);
    }
}
