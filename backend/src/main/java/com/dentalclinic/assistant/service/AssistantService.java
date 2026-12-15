package com.dentalclinic.assistant.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.assistant.client.GeminiClient;
import com.dentalclinic.assistant.config.AiProperties;
import com.dentalclinic.assistant.dto.AnswerDto;
import com.dentalclinic.assistant.dto.ConversationDto;
import com.dentalclinic.assistant.dto.MessageDto;
import com.dentalclinic.assistant.entity.DocumentType;
import com.dentalclinic.assistant.entity.FeatureType;
import com.dentalclinic.assistant.vector.VectorStore;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.security.UserPrincipal;

// Tra cứu tài liệu nội bộ (requirements 4.1, 4.4). Mỗi bước là một hàm riêng để test và ghi log từng bước
@Service
public class AssistantService {
    public static final String NOT_FOUND = "Không tìm thấy trong tài liệu nội bộ";
    // requirements 4.4: tối đa 6 tin gần nhất đưa vào prompt
    private static final int HISTORY_MESSAGES = 6;
    // Câu hỏi ngắn hơn số từ này được coi là câu nối tiếp, ghép câu hỏi trước vào truy vấn tìm kiếm
    private static final int FOLLOW_UP_WORDS = 8;
    private static final Pattern CITATION = Pattern.compile("\\[(\\d+(?:\\s*,\\s*\\d+)*)\\]");
    // BR-65: log riêng của trợ lý, không ghi nội dung câu hỏi, hồ sơ bệnh nhân hay API key
    private static final Logger AUDIT = LoggerFactory.getLogger("assistant.audit");

    private final GeminiClient geminiClient;
    private final VectorStore vectorStore;
    private final ConversationStore conversationStore;
    private final QuestionRateLimiter rateLimiter;
    private final AiProperties properties;
    private final String searchPrompt;

    public AssistantService(GeminiClient geminiClient, VectorStore vectorStore, ConversationStore conversationStore,
            QuestionRateLimiter rateLimiter, AiProperties properties) {
        this.geminiClient = geminiClient;
        this.vectorStore = vectorStore;
        this.conversationStore = conversationStore;
        this.rateLimiter = rateLimiter;
        this.properties = properties;
        this.searchPrompt = loadPrompt("prompts/tra-cuu.txt");
    }

    // BR-60: tóm tắt hồ sơ và phân tích triệu chứng chỉ của bác sĩ; người khác chỉ thấy hội thoại tra cứu
    static Set<FeatureType> visibleTypes(UserPrincipal user) {
        return Role.bac_si.name().equals(user.getRole()) ? EnumSet.allOf(FeatureType.class)
                : EnumSet.of(FeatureType.tra_cuu_tai_lieu);
    }

    public List<ConversationDto> conversations(UserPrincipal user) {
        return conversationStore.list(user.getAccountId(), visibleTypes(user));
    }

    public List<MessageDto> messages(Integer conversationId, UserPrincipal user) {
        return conversationStore.messages(conversationId, user.getAccountId(), visibleTypes(user));
    }

    // Câu hỏi đầu tiên tạo hội thoại mới
    public AnswerDto startConversation(String question, UserPrincipal user) {
        String text = validate(question, user);
        ConversationDto conversation = conversationStore.create(user.getAccountId(), FeatureType.tra_cuu_tai_lieu, text, null);
        return answer(conversation, text, user);
    }

    public AnswerDto ask(Integer conversationId, String question, UserPrincipal user) {
        // chỉ hỏi tiếp được trong hội thoại tra cứu; tóm tắt và phân tích chỉ để xem lại
        ConversationDto conversation = conversationStore.find(conversationId, user.getAccountId(),
                Set.of(FeatureType.tra_cuu_tai_lieu));
        return answer(conversation, validate(question, user), user);
    }

    private AnswerDto answer(ConversationDto conversation, String question, UserPrincipal user) {
        long start = System.currentTimeMillis();
        MessageDto saved = conversationStore.saveQuestion(conversation.conversationId(), question);
        List<MessageDto> history = conversationStore.recent(conversation.conversationId(), HISTORY_MESSAGES,
                saved.messageId());
        List<VectorStore.Hit> hits = List.of();
        long searchMs = 0;
        long geminiMs = 0;
        try {
            hits = search(searchQuery(question, history), user);
            searchMs = System.currentTimeMillis() - start;
            double best = hits.isEmpty() ? 0 : hits.get(0).score();
            String reply;
            List<ConversationStore.Source> sources = List.of();
            // BR-62: không đủ gần thì trả lời ngay, không gọi Gemini
            if (best < properties.getScoreThreshold()) {
                reply = NOT_FOUND;
            } else {
                long geminiStart = System.currentTimeMillis();
                String raw = geminiClient.generate(searchPrompt, buildTurns(history, hits, question));
                geminiMs = System.currentTimeMillis() - geminiStart;
                Cited cited = extractCitations(raw, hits);
                reply = cited.text();
                sources = cited.sources();
            }
            MessageDto answer = conversationStore.saveAnswer(conversation.conversationId(), reply, sources);
            audit(FeatureType.tra_cuu_tai_lieu, user, hits, searchMs, geminiMs, null);
            return new AnswerDto(conversation, saved, answer);
        } catch (AppException e) {
            audit(FeatureType.tra_cuu_tai_lieu, user, hits, searchMs, geminiMs, e.getResponseCode().name());
            throw e;
        }
    }

    // Kết quả một câu hỏi khi chạy bộ đánh giá: điểm cao nhất luôn được tính dù thấp hơn ngưỡng
    public record EvalResult(List<VectorStore.Hit> hits, double bestScore, String reply, List<String> citedDocuments,
            long searchMs, long geminiMs) {
    }

    // requirements 4.8: chạy đúng các bước tra cứu (tìm, đa dạng hóa, ngưỡng, Gemini, trích dẫn) cho một câu hỏi
    // nhưng không lưu hội thoại và không giới hạn số câu mỗi phút
    public EvalResult evaluate(String question, UserPrincipal user) {
        long start = System.currentTimeMillis();
        List<VectorStore.Hit> hits = search(question, user);
        long searchMs = System.currentTimeMillis() - start;
        double best = hits.isEmpty() ? 0 : hits.get(0).score();
        if (best < properties.getScoreThreshold()) {
            return new EvalResult(hits, best, NOT_FOUND, List.of(), searchMs, 0);
        }
        long geminiStart = System.currentTimeMillis();
        String raw = geminiClient.generate(searchPrompt, buildTurns(List.of(), hits, question));
        long geminiMs = System.currentTimeMillis() - geminiStart;
        Cited cited = extractCitations(raw, hits);
        Map<Integer, String> names = new HashMap<>();
        hits.forEach(hit -> names.put(hit.documentId(), hit.documentName()));
        List<String> documents = cited.sources().stream().map(source -> names.get(source.documentId())).distinct().toList();
        return new EvalResult(hits, best, cited.text(), documents, searchMs, geminiMs);
    }

    // BR-60, BR-64: kiểm tra độ dài và số câu mỗi phút trước khi làm gì khác
    private String validate(String question, UserPrincipal user) {
        String text = question == null ? "" : question.strip();
        if (text.isEmpty()) {
            throw new AppException(ResponseCode.VALIDATION_ERROR, "Vui lòng nhập câu hỏi");
        }
        if (text.length() > properties.getMaxChars()) {
            throw new AppException(ResponseCode.QUESTION_TOO_LONG,
                    "Câu hỏi tối đa " + properties.getMaxChars() + " ký tự");
        }
        if (DocumentAccess.allowedTypes(user).isEmpty()) {
            throw new AppException(ResponseCode.FORBIDDEN);
        }
        rateLimiter.acquire(user.getAccountId());
        return text;
    }

    // Câu nối tiếp ngắn ("còn răng sứ thì sao?") cần câu hỏi trước để tìm đúng chủ đề
    String searchQuery(String question, List<MessageDto> history) {
        if (question.split("\\s+").length >= FOLLOW_UP_WORDS) {
            return question;
        }
        for (int i = history.size() - 1; i >= 0; i--) {
            if ("nguoi_dung".equals(history.get(i).sender())) {
                return history.get(i).content() + "\n" + question;
            }
        }
        return question;
    }

    // BR-61: chỉ tìm trong các loại tài liệu vai trò được xem, lọc ngay trong câu SQL
    private List<VectorStore.Hit> search(String query, UserPrincipal user) {
        Set<DocumentType> allowed = DocumentAccess.allowedTypes(user);
        float[] vector = geminiClient.embedQuery(query);
        List<VectorStore.Hit> candidates = vectorStore.search(vector, allowed.stream().map(Enum::name).toList(),
                properties.getCandidateK());
        return diversify(candidates, properties.getMaxPerDoc(), properties.getTopK());
    }

    // requirements 4.4 bước 3: ứng viên đã xếp theo điểm giảm dần; mỗi tài liệu giữ tối đa maxPerDoc đoạn, lấy topK đoạn
    static List<VectorStore.Hit> diversify(List<VectorStore.Hit> candidates, int maxPerDoc, int topK) {
        Map<Integer, Integer> perDocument = new HashMap<>();
        List<VectorStore.Hit> result = new ArrayList<>();
        for (VectorStore.Hit hit : candidates) {
            if (result.size() >= topK) {
                break;
            }
            int count = perDocument.merge(hit.documentId(), 1, Integer::sum);
            if (count <= maxPerDoc) {
                result.add(hit);
            }
        }
        return result;
    }

    // BR-64: đoạn tài liệu nằm trong thẻ <tai_lieu>; lịch sử bỏ số nguồn cũ để không lẫn với số của lần này
    List<GeminiClient.Turn> buildTurns(List<MessageDto> history, List<VectorStore.Hit> hits, String question) {
        List<GeminiClient.Turn> turns = new ArrayList<>();
        for (MessageDto message : history) {
            String role = "tro_ly".equals(message.sender()) ? "model" : "user";
            String text = CITATION.matcher(message.content()).replaceAll("").strip();
            // Gemini cần các lượt xen kẽ: gộp hai tin liền nhau cùng người gửi (câu hỏi trước bị lỗi, chưa có trả lời)
            if (!turns.isEmpty() && turns.get(turns.size() - 1).role().equals(role)) {
                GeminiClient.Turn last = turns.remove(turns.size() - 1);
                text = last.text() + "\n" + text;
            }
            turns.add(new GeminiClient.Turn(role, text));
        }
        StringBuilder prompt = new StringBuilder("<tai_lieu>\n");
        for (int i = 0; i < hits.size(); i++) {
            VectorStore.Hit hit = hits.get(i);
            prompt.append('[').append(i + 1).append("] ").append(hit.documentName()).append(" – ")
                    .append(hit.location()).append('\n').append(hit.content()).append("\n\n");
        }
        prompt.append("</tai_lieu>\n\nCâu hỏi: ").append(question);
        if (!turns.isEmpty() && turns.get(turns.size() - 1).role().equals("user")) {
            GeminiClient.Turn last = turns.remove(turns.size() - 1);
            prompt.insert(0, last.text() + "\n\n");
        }
        turns.add(new GeminiClient.Turn("user", prompt.toString()));
        return turns;
    }

    // Câu trả lời đã đánh số lại nguồn theo thứ tự xuất hiện, kèm danh sách nguồn tương ứng
    record Cited(String text, List<ConversationStore.Source> sources) {
    }

    // requirements 4.4 bước 6: mỗi số [n] hợp lệ là một trích dẫn; số ngoài các đoạn đã gửi thì bỏ.
    // Đánh số lại 1, 2... để thứ tự TRICH_DAN khớp với số trong câu trả lời khi mở lại hội thoại
    static Cited extractCitations(String raw, List<VectorStore.Hit> hits) {
        if (raw.contains(NOT_FOUND)) {
            return new Cited(NOT_FOUND, List.of());
        }
        return numberCitations(raw, hits);
    }

    // Phần đánh số lại dùng chung với phân tích triệu chứng (không có câu "Không tìm thấy" riêng)
    static Cited numberCitations(String raw, List<VectorStore.Hit> hits) {
        Map<Integer, Integer> renumber = new LinkedHashMap<>();
        Matcher matcher = CITATION.matcher(raw);
        StringBuilder text = new StringBuilder();
        while (matcher.find()) {
            List<String> numbers = new ArrayList<>();
            for (String part : matcher.group(1).split(",")) {
                int n = Integer.parseInt(part.strip());
                if (n >= 1 && n <= hits.size()) {
                    int mapped = renumber.computeIfAbsent(n, k -> renumber.size() + 1);
                    String label = "[" + mapped + "]";
                    if (!numbers.contains(label)) {
                        numbers.add(label);
                    }
                }
            }
            matcher.appendReplacement(text, Matcher.quoteReplacement(String.join("", numbers)));
        }
        matcher.appendTail(text);
        List<ConversationStore.Source> sources = new ArrayList<>();
        renumber.keySet().forEach(n -> {
            VectorStore.Hit hit = hits.get(n - 1);
            sources.add(new ConversationStore.Source(hit.documentId(), hit.location()));
        });
        return new Cited(text.toString().strip(), sources);
    }

    static void audit(FeatureType feature, UserPrincipal user, List<VectorStore.Hit> hits, long searchMs, long geminiMs,
            String error) {
        AUDIT.info("chucNang={} taiKhoan={} soDoan={} diemCaoNhat={} timKiemMs={} geminiMs={} loi={}",
                feature, user.getAccountId(), hits.size(),
                hits.isEmpty() ? "-" : String.format("%.3f", hits.get(0).score()), searchMs, geminiMs,
                error == null ? "-" : error);
    }

    private static String loadPrompt(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được prompt " + path, e);
        }
    }
}
