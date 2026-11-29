package com.dentalclinic.account.dto;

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
public class DoctorUpdateRequest extends ContactRequest {

    @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    private String fullName;

    @Size(max = 100, message = "Chuyên môn tối đa 100 ký tự")
    private String specialty;

    @Size(max = 255, message = "Bằng cấp tối đa 255 ký tự")
    private String qualification;

    private String introduction;

    // Link ảnh Cloudinary do frontend tải lên; để trống = không có ảnh
    @Size(max = 255, message = "Link ảnh tối đa 255 ký tự")
    private String avatarUrl;

    @NotNull(message = "Trạng thái làm việc không được để trống")
    private EmploymentStatus employmentStatus;
}
