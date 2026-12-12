package com.dentalclinic.assistant.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SummaryRequest {
    @NotNull(message = "Thiếu mã lịch hẹn")
    private Integer appointmentId;
}
