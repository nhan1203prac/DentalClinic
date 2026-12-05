package com.dentalclinic.treatment.dto;

import com.dentalclinic.treatment.entity.PlanStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PlanUpdateRequest {
    @NotBlank(message = "Tên lộ trình không được để trống")
    @Size(max = 150, message = "Tên lộ trình tối đa 150 ký tự")
    private String planName;

    // dang_thuc_hien hoặc tam_dung, bỏ trống là giữ nguyên
    private PlanStatus status;
}
