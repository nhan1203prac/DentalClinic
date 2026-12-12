package com.dentalclinic.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

// Độ dài tối đa của triệu chứng kiểm tra trong ClinicalAssistantService theo app.ai.max-chars
@Getter
@Setter
public class AnalysisRequest {
    @NotNull(message = "Thiếu mã lịch hẹn")
    private Integer appointmentId;

    @NotBlank(message = "Vui lòng nhập triệu chứng")
    private String symptoms;
}
