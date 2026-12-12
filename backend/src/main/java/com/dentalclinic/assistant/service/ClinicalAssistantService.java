package com.dentalclinic.assistant.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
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

// Tóm tắt hồ sơ khám (requirements 4.5) và phân tích triệu chứng (4.6), chỉ bác sĩ, từ trang Khám của lượt đang khám.
// Mỗi lần bấm tạo một HOI_THOAI mới đúng loại, có ma_benh_nhan (BR-63). Không giữ transaction trong lúc chờ Gemini
@Service
public class ClinicalAssistantService {
    // BR-63
    public static final String ANALYSIS_WARNING = "Gợi ý chỉ mang tính tham khảo, bác sĩ là người quyết định.";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    // requirements 4.6: phân tích chỉ dùng phác đồ và hướng dẫn kỹ thuật
    private static final Set<DocumentType> ANALYSIS_TYPES =
            EnumSet.of(DocumentType.phac_do, DocumentType.huong_dan_ky_thuat);

    private final GeminiClient geminiClient;
    private final VectorStore vectorStore;
    private final ConversationStore conversationStore;
    private final ClinicalDataService clinicalDataService;
    private final QuestionRateLimiter rateLimiter;
    private final AiProperties properties;
    private final Clock clock;
    private final String summaryPrompt;
    private final String analysisPrompt;

    public ClinicalAssistantService(GeminiClient geminiClient, VectorStore vectorStore,
            ConversationStore conversationStore, ClinicalDataService clinicalDataService,
            QuestionRateLimiter rateLimiter, AiProperties properties, Clock clock) {
        this.geminiClient = geminiClient;
        this.vectorStore = vectorStore;
        this.conversationStore = conversationStore;
        this.clinicalDataService = clinicalDataService;
        this.rateLimiter = rateLimiter;
        this.properties = properties;
        this.clock = clock;
        this.summaryPrompt = loadPrompt("prompts/tom-tat.txt");
        this.analysisPrompt = loadPrompt("prompts/phan-tich.txt");
    }

    public AnswerDto summarize(Integer appointmentId, UserPrincipal user) {
        ClinicalDataService.Context context = clinicalDataService.load(appointmentId, user);
        rateLimiter.acquire(user.getAccountId());
        ConversationDto conversation = conversationStore.create(user.getAccountId(), FeatureType.tom_tat_ho_so,
                title("Tóm tắt", context), context.patientId());
        MessageDto question = conversationStore.saveQuestion(conversation.conversationId(), "Tóm tắt hồ sơ khám");
        long start = System.currentTimeMillis();
        try {
            String prompt = "<du_lieu_benh_nhan>\n" + context.summaryData() + "\n</du_lieu_benh_nhan>\n\nHãy tóm tắt hồ sơ.";
            String reply = geminiClient.generate(summaryPrompt, List.of(new GeminiClient.Turn("user", prompt)));
            MessageDto answer = conversationStore.saveAnswer(conversation.conversationId(), reply, List.of());
            AssistantService.audit(FeatureType.tom_tat_ho_so, user, List.of(), 0, System.currentTimeMillis() - start, null);
            return new AnswerDto(conversation, question, answer);
        } catch (AppException e) {
            AssistantService.audit(FeatureType.tom_tat_ho_so, user, List.of(), 0, System.currentTimeMillis() - start,
                    e.getResponseCode().name());
            throw e;
        }
    }

    public AnswerDto analyze(Integer appointmentId, String symptoms, UserPrincipal user) {
        String text = symptoms == null ? "" : symptoms.strip();
        if (text.isEmpty()) {
            throw new AppException(ResponseCode.VALIDATION_ERROR, "Vui lòng nhập triệu chứng");
        }
        if (text.length() > properties.getMaxChars()) {
            throw new AppException(ResponseCode.QUESTION_TOO_LONG,
                    "Triệu chứng tối đa " + properties.getMaxChars() + " ký tự");
        }
        ClinicalDataService.Context context = clinicalDataService.load(appointmentId, user);
        rateLimiter.acquire(user.getAccountId());
        ConversationDto conversation = conversationStore.create(user.getAccountId(), FeatureType.phan_tich_trieu_chung,
                title("Phân tích", context), context.patientId());
        MessageDto question = conversationStore.saveQuestion(conversation.conversationId(), "Phân tích triệu chứng: " + text);
        long start = System.currentTimeMillis();
        List<VectorStore.Hit> hits = List.of();
        long searchMs = 0;
        long geminiMs = 0;
        try {
            hits = findProtocols(text, user);
            searchMs = System.currentTimeMillis() - start;
            long geminiStart = System.currentTimeMillis();
            String reply = geminiClient.generate(analysisPrompt,
                    List.of(new GeminiClient.Turn("user", analysisPrompt(context, text, hits))));
            geminiMs = System.currentTimeMillis() - geminiStart;
            AssistantService.Cited cited = AssistantService.numberCitations(reply, hits);
            // BR-63: câu cảnh báo do hệ thống thêm, không phụ thuộc vào việc AI có viết hay không
            MessageDto answer = conversationStore.saveAnswer(conversation.conversationId(),
                    cited.text() + "\n\n" + ANALYSIS_WARNING, cited.sources());
            AssistantService.audit(FeatureType.phan_tich_trieu_chung, user, hits, searchMs, geminiMs, null);
            return new AnswerDto(conversation, question, answer);
        } catch (AppException e) {
            AssistantService.audit(FeatureType.phan_tich_trieu_chung, user, hits, searchMs, geminiMs,
                    e.getResponseCode().name());
            throw e;
        }
    }

    // Tìm trong phác đồ và hướng dẫn kỹ thuật (BR-61 vẫn áp dụng); chỉ giữ đoạn đạt ngưỡng điểm (BR-62)
    private List<VectorStore.Hit> findProtocols(String symptoms, UserPrincipal user) {
        Set<DocumentType> allowed = EnumSet.copyOf(ANALYSIS_TYPES);
        allowed.retainAll(DocumentAccess.allowedTypes(user));
        float[] vector = geminiClient.embedQuery(symptoms);
        List<VectorStore.Hit> candidates = vectorStore.search(vector, allowed.stream().map(Enum::name).toList(),
                properties.getCandidateK());
        return AssistantService.diversify(candidates, properties.getMaxPerDoc(), properties.getTopK()).stream()
                .filter(h -> h.score() >= properties.getScoreThreshold()).toList();
    }

    // Dữ liệu và đoạn tài liệu đặt trong thẻ riêng (BR-64)
    static String analysisPrompt(ClinicalDataService.Context context, String symptoms, List<VectorStore.Hit> hits) {
        StringBuilder prompt = new StringBuilder("<du_lieu_benh_nhan>\n").append(context.analysisData())
                .append("\n</du_lieu_benh_nhan>\n\n<trieu_chung>\n")
                .append(symptoms.replace('<', '‹').replace('>', '›')).append("\n</trieu_chung>\n\n<tai_lieu>\n");
        for (int i = 0; i < hits.size(); i++) {
            VectorStore.Hit hit = hits.get(i);
            prompt.append('[').append(i + 1).append("] ").append(hit.documentName()).append(" – ")
                    .append(hit.location()).append('\n').append(hit.content()).append("\n\n");
        }
        return prompt.append("</tai_lieu>\n\nHãy phân tích triệu chứng.").toString();
    }

    private String title(String prefix, ClinicalDataService.Context context) {
        return prefix + " – " + context.patientName() + " – " + LocalDate.now(clock).format(DATE);
    }

    private static String loadPrompt(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được prompt " + path, e);
        }
    }
}
