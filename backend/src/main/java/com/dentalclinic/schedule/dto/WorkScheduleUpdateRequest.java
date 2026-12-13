package com.dentalclinic.schedule.dto;

import java.time.LocalTime;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Chuyển nghỉ hoặc đổi giờ một buổi đã có. Trường để trống (null) = giữ nguyên; note = "" để xóa ghi chú.
@Getter
@Setter
@NoArgsConstructor
public class WorkScheduleUpdateRequest {

    private LocalTime startTime;

    private LocalTime endTime;

    private ScheduleStatus status;

    @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
    private String note;

    // true: chỉ trả danh sách lịch hẹn sẽ bị ảnh hưởng, không lưu gì (để hiện hộp xác nhận)
    private boolean dryRun;

    // true: đổi lịch và hủy luôn các lịch hẹn bị ảnh hưởng, gửi thông báo (BR-15)
    private boolean cancelAffected;

    @Size(max = 255, message = "Lời nhắn tối đa 255 ký tự")
    private String message;
}
