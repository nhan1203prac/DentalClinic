package com.dentalclinic.assistant.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// Cấu hình trợ lý AI (BR-62, BR-64), ở application.properties (app.ai.*)
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {
    // requirements 4.4: lấy candidateK ứng viên gần nhất, mỗi tài liệu giữ tối đa maxPerDoc đoạn,
    // gửi topK đoạn điểm cao nhất cho Gemini (để một tài liệu nhiều đoạn ngắn không chiếm hết chỗ)
    private int candidateK = 20;
    private int maxPerDoc = 2;
    private int topK = 6;
    // BR-62: đoạn tốt nhất có điểm cosine dưới ngưỡng này thì trả "Không tìm thấy", không gọi Gemini
    private double scoreThreshold = 0.65;
    // BR-64: độ dài tối đa của câu hỏi và số câu mỗi phút của một tài khoản
    private int maxChars = 1000;
    private int questionsPerMinute = 20;
}
