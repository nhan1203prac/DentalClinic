package com.dentalclinic.account.dto;

import java.time.LocalDate;
import com.dentalclinic.account.entity.EmploymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class StaffUpdateRequest extends ContactRequest {

    @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    private String fullName;

    private LocalDate hireDate;

    // Link ảnh Cloudinary do frontend tải lên; để trống = không có ảnh
    private String avatarUrl;

    @NotNull(message = "Trạng thái làm việc không được để trống")
    private EmploymentStatus employmentStatus;
}
