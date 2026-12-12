package com.dentalclinic.assistant.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import com.dentalclinic.assistant.config.GeminiProperties;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;

// Gọi Gemini qua REST: tạo embedding và sinh câu trả lời. Timeout theo cấu hình; lỗi mạng hoặc 5xx thử lại 1 lần, 429 chờ rồi thử lại tối đa 3 lần.
// Không ghi API key hay nội dung gửi đi vào log (BR-65)
@Slf4j
@Component
public class GeminiClient {
    // Giới hạn số yêu cầu trong một lần gọi batchEmbedContents
    private static final int EMBED_BATCH = 100;
    private static final int MAX_RATE_LIMIT_ATTEMPTS = 3;
    private static final long MAX_RETRY_DELAY_MS = 30_000;

    // Một lượt hội thoại gửi cho Gemini; role là "user" hoặc "model"
    public record Turn(String role, String text) {
    }

    private final GeminiProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient http;

    public GeminiClient(GeminiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    // Embedding cho các đoạn tài liệu khi nạp
    public List<float[]> embedDocuments(List<String> texts) {
        List<float[]> result = new ArrayList<>();
        for (int from = 0; from < texts.size(); from += EMBED_BATCH) {
            List<Map<String, Object>> requests = new ArrayList<>();
            for (String text : texts.subList(from, Math.min(texts.size(), from + EMBED_BATCH))) {
                requests.add(embedRequest(text, "RETRIEVAL_DOCUMENT"));
            }
            JsonNode body = post(modelUrl(properties.getEmbeddingModel(), "batchEmbedContents"), Map.of("requests", requests));
            for (JsonNode embedding : body.path("embeddings")) {
                result.add(toVector(embedding.path("values")));
            }
        }
        if (result.size() != texts.size()) {
            throw new AppException(ResponseCode.AI_UNAVAILABLE, "Gemini trả về thiếu embedding");
        }
        return result;
    }

    // Embedding cho câu hỏi khi tìm kiếm
    public float[] embedQuery(String text) {
        JsonNode body = post(modelUrl(properties.getEmbeddingModel(), "embedContent"), embedRequest(text, "RETRIEVAL_QUERY"));
        return toVector(body.path("embedding").path("values"));
    }

    // Sinh câu trả lời từ system prompt và các lượt hội thoại
    public String generate(String systemInstruction, List<Turn> turns) {
        List<Map<String, Object>> contents = turns.stream()
                .map(t -> Map.<String, Object>of("role", t.role(), "parts", List.of(Map.of("text", t.text()))))
                .toList();
        Map<String, Object> request = new HashMap<>(Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))),
                "contents", contents));
        if (properties.getThinkingLevel() != null && !properties.getThinkingLevel().isBlank()) {
            request.put("generationConfig",
                    Map.of("thinkingConfig", Map.of("thinkingLevel", properties.getThinkingLevel())));
        }
        JsonNode body = generateWithFallback(request);
        StringBuilder text = new StringBuilder();
        for (JsonNode part : body.path("candidates").path(0).path("content").path("parts")) {
            text.append(part.path("text").asText(""));
        }
        if (text.isEmpty()) {
            throw new AppException(ResponseCode.AI_UNAVAILABLE, "Gemini không trả về nội dung");
        }
        return text.toString().trim();
    }

    // Model chính lỗi, quá tải hoặc quá fallbackAfterSeconds giây thì chuyển ngay sang model dự phòng,
    // không thử lại model chính để người dùng không phải chờ lâu
    private JsonNode generateWithFallback(Map<String, Object> request) {
        String fallback = properties.getFallbackChatModel();
        if (fallback == null || fallback.isBlank() || fallback.equals(properties.getChatModel())) {
            return post(modelUrl(properties.getChatModel(), "generateContent"), request, properties.getTimeoutSeconds(), true);
        }
        try {
            return post(modelUrl(properties.getChatModel(), "generateContent"), request,
                    properties.getFallbackAfterSeconds(), false);
        } catch (AppException e) {
            log.warn("Model {} không phản hồi, chuyển sang model dự phòng {}", properties.getChatModel(), fallback);
            return post(modelUrl(fallback, "generateContent"), request, properties.getTimeoutSeconds(), true);
        }
    }

    private Map<String, Object> embedRequest(String text, String taskType) {
        return Map.of(
                "model", "models/" + properties.getEmbeddingModel(),
                "content", Map.of("parts", List.of(Map.of("text", text))),
                "taskType", taskType,
                "outputDimensionality", properties.getEmbeddingDimensions());
    }

    private String modelUrl(String model, String method) {
        return properties.getBaseUrl() + "/models/" + model + ":" + method;
    }

    private float[] toVector(JsonNode values) {
        if (values.size() != properties.getEmbeddingDimensions()) {
            throw new AppException(ResponseCode.AI_UNAVAILABLE, "Số chiều embedding không đúng cấu hình");
        }
        float[] vector = new float[values.size()];
        for (int i = 0; i < vector.length; i++) {
            vector[i] = (float) values.get(i).asDouble();
        }
        return vector;
    }

    private JsonNode post(String url, Object payload) {
        return post(url, payload, properties.getTimeoutSeconds(), true);
    }

    // retry = true: lỗi mạng hoặc 5xx thử lại 1 lần, 429 chờ rồi thử lại tối đa 3 lần; false: chỉ gọi 1 lần
    private JsonNode post(String url, Object payload, int timeoutSeconds, boolean retry) {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new AppException(ResponseCode.AI_UNAVAILABLE, "Chưa cấu hình API key Gemini");
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(payload);
        } catch (IOException e) {
            throw new AppException(ResponseCode.AI_UNAVAILABLE);
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", properties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        for (int attempt = 1; ; attempt++) {
            try {
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();
                if (status / 100 == 2) {
                    return objectMapper.readTree(response.body());
                }
                log.warn("Gemini trả mã {} (lần {})", status, attempt);
                // 429: vượt hạn mức theo phút, chờ theo gợi ý của Gemini rồi thử lại (tối đa 3 lần)
                if (retry && status == 429 && attempt < MAX_RATE_LIMIT_ATTEMPTS) {
                    Thread.sleep(retryDelayMillis(response.body()));
                    continue;
                }
                if (!retry || status < 500 || attempt >= 2) {
                    throw new AppException(ResponseCode.AI_UNAVAILABLE);
                }
            } catch (IOException e) {
                log.warn("Gọi Gemini lỗi mạng (lần {}): {}", attempt, e.getClass().getSimpleName());
                if (!retry || attempt >= 2) {
                    throw new AppException(ResponseCode.AI_UNAVAILABLE);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AppException(ResponseCode.AI_UNAVAILABLE);
            }
        }
    }

    // Đọc retryDelay (vd "23s") trong lỗi 429; không có thì chờ 5 giây, tối đa 30 giây
    private long retryDelayMillis(String body) {
        try {
            for (JsonNode detail : objectMapper.readTree(body).path("error").path("details")) {
                String delay = detail.path("retryDelay").asText("");
                if (delay.endsWith("s")) {
                    double seconds = Double.parseDouble(delay.substring(0, delay.length() - 1));
                    return Math.min(MAX_RETRY_DELAY_MS, Math.max(1000, (long) (seconds * 1000) + 500));
                }
            }
        } catch (IOException | NumberFormatException e) {
            // dùng thời gian chờ mặc định
        }
        return 5000;
    }
}
