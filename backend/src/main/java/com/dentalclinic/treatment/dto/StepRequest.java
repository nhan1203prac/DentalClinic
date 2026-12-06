package com.dentalclinic.treatment.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// BR-40: một bước của lộ trình. Dịch vụ bắt buộc để bệnh nhân đặt được lịch tái khám từ bước (BR-44)
@Getter
@Setter
@NoArgsConstructor
public class StepRequest {
    @NotNull(message = "Chưa chọn dịch vụ cho bước")
    private Integer serviceId;

    @NotBlank(message = "Nội dung bước không được để trống")
    @Size(max = 2000, message = "Nội dung bước tối đa 2000 ký tự")
    private String content;

    private LocalDate plannedDate;
}
