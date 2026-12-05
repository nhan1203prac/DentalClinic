package com.dentalclinic.appointment.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class StaffCancelRequest {
    // Lời nhắn thêm vào thông báo gửi người đặt lịch, không bắt buộc
    @Size(max = 255, message = "Lời nhắn tối đa 255 ký tự")
    private String message;
}
