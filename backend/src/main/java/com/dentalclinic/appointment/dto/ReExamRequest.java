package com.dentalclinic.appointment.dto;

import java.time.LocalTime;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// BR-44: đặt lịch tái khám từ một bước; người khám và dịch vụ lấy theo bước
@Getter
@Setter
@NoArgsConstructor
public class ReExamRequest {
    @NotNull(message = "Chưa chọn bước điều trị")
    private Integer stepId;

    @NotNull(message = "Chưa chọn buổi làm việc")
    private Integer scheduleId;

    @NotNull(message = "Chưa chọn giờ hẹn")
    private LocalTime appointmentTime;

    // Bỏ trống thì hệ thống ghi "Tái khám: nội dung bước"
    @Size(max = 500, message = "Lý do khám tối đa 500 ký tự")
    private String reason;
}
