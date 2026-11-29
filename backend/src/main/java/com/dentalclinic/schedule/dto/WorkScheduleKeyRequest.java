package com.dentalclinic.schedule.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Khóa tự nhiên của một ô lịch: (bác sĩ, ngày)
@Getter
@Setter
@NoArgsConstructor
public class WorkScheduleKeyRequest {

    @NotNull(message = "Chưa chọn bác sĩ")
    private Integer doctorId;

    @NotNull(message = "Chưa chọn ngày")
    private LocalDate workDate;
}
