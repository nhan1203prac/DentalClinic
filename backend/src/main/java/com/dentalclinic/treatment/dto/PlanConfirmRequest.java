package com.dentalclinic.treatment.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Xác nhận một lần khi dừng lộ trình hoặc hủy bước còn lịch hẹn (BR-46)
@Getter
@Setter
@NoArgsConstructor
public class PlanConfirmRequest {
    // true: chỉ trả danh sách lịch hẹn sẽ bị ảnh hưởng, không lưu gì
    private boolean dryRun;

    // true: thay đổi lộ trình và hủy luôn các lịch hẹn đó, gửi thông báo
    private boolean cancelAffected;

    @Size(max = 255, message = "Lời nhắn tối đa 255 ký tự")
    private String message;
}
