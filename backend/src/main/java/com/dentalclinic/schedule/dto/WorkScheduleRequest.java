package com.dentalclinic.schedule.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Một ô của lưới tuần: bác sĩ + ngày (BR-10)
@Getter
@Setter
@NoArgsConstructor
public class WorkScheduleRequest {

    @NotNull(message = "Chưa chọn bác sĩ")
    private Integer doctorId;

    @NotNull(message = "Chưa chọn ngày")
    private LocalDate workDate;

    @NotNull(message = "Giờ bắt đầu không được để trống")
    private LocalTime startTime;

    @NotNull(message = "Giờ kết thúc không được để trống")
    private LocalTime endTime;

    @NotNull(message = "Trạng thái không được để trống")
    private ScheduleStatus status;

    @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
    private String note;
}
