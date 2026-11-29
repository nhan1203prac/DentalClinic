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
}
