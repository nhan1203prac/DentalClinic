package com.dentalclinic.treatment.dto;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PlanCreateRequest {
    @NotNull(message = "Chưa chọn người khám")
    private Integer patientId;

    @NotBlank(message = "Tên lộ trình không được để trống")
    @Size(max = 150, message = "Tên lộ trình tối đa 150 ký tự")
    private String planName;

    // Thứ tự bước theo thứ tự trong danh sách
    @NotEmpty(message = "Lộ trình cần ít nhất một bước")
    @Size(max = 30, message = "Tối đa 30 bước")
    private List<@Valid @NotNull(message = "Bước không hợp lệ") StepRequest> steps;
}
