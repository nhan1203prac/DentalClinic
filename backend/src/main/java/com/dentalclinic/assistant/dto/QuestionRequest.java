package com.dentalclinic.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

// Độ dài tối đa kiểm tra trong AssistantService theo app.ai.max-chars (BR-64)
@Getter
@Setter
public class QuestionRequest {
    @NotBlank(message = "Vui lòng nhập câu hỏi")
    private String question;
}
