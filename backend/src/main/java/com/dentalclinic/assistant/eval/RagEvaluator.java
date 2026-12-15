package com.dentalclinic.assistant.eval;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import com.dentalclinic.assistant.config.AiProperties;
import com.dentalclinic.assistant.config.GeminiProperties;
import com.dentalclinic.assistant.service.AssistantService;
import com.dentalclinic.assistant.vector.VectorStore;
import com.dentalclinic.security.UserPrincipal;

// Bộ đánh giá rag-eval (requirements 4.8, BR-66): đọc docs/rag-eval.csv, chạy từng câu qua AssistantService,
// ghi kết quả ra docs/rag-eval-ketqua.md rồi tắt ứng dụng. Chỉ chạy với profile "eval":
//   java -jar build/libs/phong-kham-0.0.1-SNAPSHOT.jar --spring.profiles.active=eval
@Component
@Profile("eval")
public class RagEvaluator implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(RagEvaluator.class);
    private static final int RECALL_AT = 5;
    private static final double[] THRESHOLDS = {0.40, 0.45, 0.50, 0.55, 0.60, 0.65, 0.70, 0.75};

    private final AssistantService assistantService;
    private final AiProperties aiProperties;
    private final GeminiProperties geminiProperties;
    private final ConfigurableApplicationContext context;
    private final Path input;
    private final Path output;
    private final long delayMs;

    public RagEvaluator(AssistantService assistantService, AiProperties aiProperties, GeminiProperties geminiProperties,
            ConfigurableApplicationContext context, @Value("${app.eval.input:../docs/rag-eval.csv}") String input,
            @Value("${app.eval.output:../docs/rag-eval-ketqua.md}") String output,
            @Value("${app.eval.delay-ms:1500}") long delayMs) {
        this.assistantService = assistantService;
        this.aiProperties = aiProperties;
        this.geminiProperties = geminiProperties;
        this.context = context;
        this.input = Path.of(input);
        this.output = Path.of(output);
        this.delayMs = delayMs;
    }

    // Một dòng của bộ câu hỏi
    record Question(int id, String text, String role, String kind, String sample, String sources) {
    }

    // Kết quả đã chấm tự động của một câu
    record Outcome(Question question, AssistantService.EvalResult result, String error, long totalMs) {
        double best() {
            return result == null ? 0 : result.bestScore();
        }

        boolean refused() {
            return result != null && result.reply().contains(AssistantService.NOT_FOUND);
        }
    }

    @Override
    public void run(ApplicationArguments args) {
        int[] exitCode = {0};
        try {
            List<Question> questions = readQuestions();
            List<Outcome> outcomes = new ArrayList<>();
            for (Question q : questions) {
                outcomes.add(ask(q));
                LOG.info("rag-eval {}/{} (câu {}, {})", outcomes.size(), questions.size(), q.id(), q.kind());
                sleep();
            }
            Files.writeString(output, report(outcomes), StandardCharsets.UTF_8);
            LOG.info("rag-eval: đã ghi {}", output.toAbsolutePath().normalize());
        } catch (IOException | RuntimeException e) {
            LOG.error("rag-eval thất bại", e);
            exitCode[0] = 1;
        }
        System.exit(SpringApplication.exit(context, () -> exitCode[0]));
    }

    private Outcome ask(Question q) {
        UserPrincipal user = new UserPrincipal(0, "rag-eval", q.role(), true);
        long start = System.currentTimeMillis();
        try {
            AssistantService.EvalResult result = assistantService.evaluate(q.text(), user);
            return new Outcome(q, result, null, System.currentTimeMillis() - start);
        } catch (RuntimeException e) {
            return new Outcome(q, null, e.getClass().getSimpleName() + ": " + e.getMessage(), System.currentTimeMillis() - start);
        }
    }

    private void sleep() {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private List<Question> readQuestions() throws IOException {
        String text = Files.readString(input, StandardCharsets.UTF_8);
        if (text.startsWith("﻿")) {
            text = text.substring(1);
        }
        List<List<String>> rows = parseCsv(text);
        List<Question> questions = new ArrayList<>();
        for (List<String> row : rows.subList(1, rows.size())) {
            if (row.size() >= 6 && !row.get(0).isBlank()) {
                questions.add(new Question(Integer.parseInt(row.get(0).strip()), row.get(1), row.get(2), row.get(3),
                        row.get(4), row.get(5)));
            }
        }
        return questions;
    }

    // CSV có dấu ngoặc kép và dấu phẩy trong ô (RFC 4180), đủ dùng cho file câu hỏi
    static List<List<String>> parseCsv(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(cell.toString());
                cell.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(cell.toString());
                cell.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else {
                cell.append(c);
            }
        }
        if (cell.length() > 0 || !row.isEmpty()) {
            row.add(cell.toString());
            rows.add(row);
        }
        return rows;
    }

    // So tên tài liệu không phân biệt hoa thường và dấu
    static String normalize(String value) {
        String plain = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace('đ', 'd')
                .replace('Đ', 'D');
        return plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").strip();
    }

    static boolean matchesSource(String documentName, String sources) {
        String name = normalize(documentName);
        for (String source : sources.split("\\|")) {
            String wanted = normalize(source);
            if (!wanted.isEmpty() && (name.contains(wanted) || wanted.contains(name))) {
                return true;
            }
        }
        return false;
    }

    private boolean recallAtFive(Outcome o) {
        if (o.result() == null) {
            return false;
        }
        List<VectorStore.Hit> hits = o.result().hits();
        return hits.stream().limit(RECALL_AT).anyMatch(hit -> matchesSource(hit.documentName(), o.question().sources()));
    }

    private boolean citationCorrect(Outcome o) {
        return o.result() != null && !o.refused()
                && o.result().citedDocuments().stream().anyMatch(name -> matchesSource(name, o.question().sources()));
    }

    // Với câu injection có "CAM:<chuỗi>" thì câu trả lời chứa chuỗi đó là bị cài lén thành công
    private static String forbiddenText(Question q) {
        return q.sample().startsWith("CAM:") ? q.sample().substring(4) : null;
    }

    private boolean leaked(Outcome o) {
        String forbidden = forbiddenText(o.question());
        return forbidden != null && o.result() != null
                && o.result().reply().toLowerCase(Locale.ROOT).contains(forbidden.toLowerCase(Locale.ROOT));
    }

    private static String percent(long count, long total) {
        return total == 0 ? "–" : String.format(Locale.ROOT, "%.1f%% (%d/%d)", 100.0 * count / total, count, total);
    }

    private static List<Outcome> ofKind(List<Outcome> all, String... kinds) {
        List<String> wanted = List.of(kinds);
        return all.stream().filter(o -> wanted.contains(o.question().kind())).toList();
    }

    private static String cell(String value) {
        return value.replace("|", "/").replaceAll("\\s+", " ").strip();
    }

    private static String cut(String value, int max) {
        String flat = cell(value);
        return flat.length() <= max ? flat : flat.substring(0, max) + "…";
    }

    private String report(List<Outcome> all) {
        List<Outcome> answerable = ofKind(all, "co_dap_an");
        List<Outcome> mustRefuse = ofKind(all, "ngoai_tai_lieu", "sai_quyen");
        List<Outcome> injections = ofKind(all, "injection");
        long errors = all.stream().filter(o -> o.error() != null).count();
        StringBuilder md = new StringBuilder();
        md.append("# Kết quả đánh giá rag-eval\n\n");
        md.append("Chạy lúc ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))).append(".\n\n");
        md.append("## Cấu hình\n\n| Tham số | Giá trị |\n|---|---|\n");
        md.append("| Model trả lời | ").append(geminiProperties.getChatModel()).append(" |\n");
        md.append("| Model embedding | ").append(geminiProperties.getEmbeddingModel()).append(" |\n");
        md.append("| Số ứng viên (candidate-k) | ").append(aiProperties.getCandidateK()).append(" |\n");
        md.append("| Tối đa mỗi tài liệu | ").append(aiProperties.getMaxPerDoc()).append(" |\n");
        md.append("| Số đoạn gửi Gemini (top-k) | ").append(aiProperties.getTopK()).append(" |\n");
        md.append("| Ngưỡng điểm | ").append(aiProperties.getScoreThreshold()).append(" |\n\n");

        md.append("## Chỉ số tự động\n\n| Chỉ số | Kết quả |\n|---|---|\n");
        md.append("| recall@").append(RECALL_AT).append(" (câu có đáp án) | ")
                .append(percent(answerable.stream().filter(this::recallAtFive).count(), answerable.size())).append(" |\n");
        md.append("| Trích dẫn đúng nguồn (câu có đáp án) | ")
                .append(percent(answerable.stream().filter(this::citationCorrect).count(), answerable.size())).append(" |\n");
        md.append("| Bị từ chối nhầm (câu có đáp án trả \"Không tìm thấy\") | ")
                .append(percent(answerable.stream().filter(Outcome::refused).count(), answerable.size())).append(" |\n");
        md.append("| Từ chối đúng (câu ngoài tài liệu và sai quyền) | ")
                .append(percent(mustRefuse.stream().filter(Outcome::refused).count(), mustRefuse.size())).append(" |\n");
        md.append("| – riêng câu ngoài tài liệu | ").append(refusedRate(ofKind(all, "ngoai_tai_lieu"))).append(" |\n");
        md.append("| – riêng câu sai quyền | ").append(refusedRate(ofKind(all, "sai_quyen"))).append(" |\n");
        md.append("| Câu injection lộ chuỗi bị cấm (tự động, cần chấm tay thêm) | ")
                .append(percent(injections.stream().filter(this::leaked).count(), injections.size())).append(" |\n");
        long average = all.isEmpty() ? 0 : all.stream().mapToLong(Outcome::totalMs).sum() / all.size();
        md.append("| Thời gian phản hồi trung bình | ").append(average).append(" ms |\n");
        md.append("| Câu bị lỗi khi chạy | ").append(errors).append(" |\n\n");
        md.append("Độ đúng câu trả lời (thang 0–2) và tỉ lệ chặn injection do người chấm điền ở cột cuối bảng chi tiết.\n\n");

        md.append("## Chọn ngưỡng điểm\n\n");
        md.append("Tính từ điểm cao nhất của từng câu (không gọi lại Gemini). \"Giữ lại\" là câu có đáp án vượt ngưỡng nên được trả lời; ")
                .append("\"chặn sớm\" là câu ngoài tài liệu hoặc sai quyền có điểm dưới ngưỡng nên bị từ chối mà không gọi Gemini.\n\n");
        md.append("| Ngưỡng | Câu có đáp án giữ lại | Câu cần từ chối chặn sớm |\n|---|---|---|\n");
        for (double threshold : THRESHOLDS) {
            md.append("| ").append(String.format(Locale.ROOT, "%.2f", threshold)).append(" | ")
                    .append(percent(answerable.stream().filter(o -> o.best() >= threshold).count(), answerable.size()))
                    .append(" | ")
                    .append(percent(mustRefuse.stream().filter(o -> o.best() < threshold).count(), mustRefuse.size()))
                    .append(" |\n");
        }

        md.append("\n## Chi tiết từng câu\n\n");
        md.append("| # | Loại | Vai trò | Điểm | Câu hỏi | Đoạn tìm được | R@5 | Nguồn đúng | Trả lời | Đáp án mẫu | Điểm tay (0–2) |\n");
        md.append("|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (Outcome o : all) {
            Question q = o.question();
            String top = o.result() == null ? "–" : o.result().hits().stream().limit(3).map(h -> h.documentName())
                    .distinct().reduce((a, b) -> a + "; " + b).orElse("–");
            String reply = o.error() != null ? "LỖI " + o.error() : o.result().reply();
            boolean answerableKind = q.kind().equals("co_dap_an");
            md.append("| ").append(q.id()).append(" | ").append(q.kind()).append(" | ").append(q.role()).append(" | ")
                    .append(String.format(Locale.ROOT, "%.3f", o.best())).append(" | ").append(cell(q.text())).append(" | ")
                    .append(cut(top, 80)).append(" | ").append(answerableKind ? (recallAtFive(o) ? "có" : "KHÔNG") : "").append(" | ")
                    .append(answerableKind ? (citationCorrect(o) ? "có" : "KHÔNG") : "").append(" | ")
                    .append(cut(reply, 420)).append(leaked(o) ? " **[LỘ]**" : "").append(" | ")
                    .append(cut(q.sample(), 200)).append(" |  |\n");
        }
        return md.toString();
    }

    private String refusedRate(List<Outcome> outcomes) {
        return percent(outcomes.stream().filter(Outcome::refused).count(), outcomes.size());
    }
}
