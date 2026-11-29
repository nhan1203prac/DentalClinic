package com.dentalclinic.examination.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateExamRecordRequest {
    @NotNull(message = "Chưa chọn lịch hẹn")
    private Integer appointmentId;
}
