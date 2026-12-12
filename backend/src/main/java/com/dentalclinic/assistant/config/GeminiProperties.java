package com.dentalclinic.assistant.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// Cấu hình Gemini (app.gemini.*). API key nằm trong application-local.properties, không ghi vào code
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.gemini")
public class GeminiProperties {
    private String apiKey = "";
    private String baseUrl = "https://generativelanguage.googleapis.com/v1beta";
    private String chatModel = "gemini-3.5-flash";
    // Model dự phòng khi model chính lỗi, quá tải hoặc chậm; để trống thì không dùng
    private String fallbackChatModel = "gemini-3.5-flash-lite";
    // Có model dự phòng: model chính chỉ được gọi 1 lần, chờ tối đa số giây này rồi chuyển sang dự phòng
    private int fallbackAfterSeconds = 15;
    private String embeddingModel = "gemini-embedding-2";
    // Phải khớp số chiều cột vector trong kho PostgreSQL
    private int embeddingDimensions = 768;
    private int timeoutSeconds = 30;
    // Mức suy nghĩ của model Gemini 3 khi trả lời (minimal, low, medium, high); để trống thì theo mặc định của model.
    // Trả lời bám tài liệu không cần suy nghĩ nhiều, minimal nhanh hơn vài lần
    private String thinkingLevel = "minimal";
}
