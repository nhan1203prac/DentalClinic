package com.dentalclinic.account.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Tạo nhân viên: tài khoản và hồ sơ cùng lúc (BR-04)
@Getter
@Setter
@NoArgsConstructor
public class StaffRequest extends NewAccountRequest {

    @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    private String fullName;

    private LocalDate hireDate;

    // Link ảnh Cloudinary do frontend tải lên; để trống = không có ảnh
    private String avatarUrl;
}
