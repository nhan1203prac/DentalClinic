package com.dentalclinic.schedule.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class WorkScheduleDto {
    private final Integer scheduleId;
    private final Integer doctorId;
    private final LocalDate workDate;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final ScheduleStatus status;
    private final String note;
    // Số lịch hẹn còn hiệu lực; > 0 thì ô không sửa hay xóa trực tiếp được (BR-15, BR-16)
    private final long appointmentCount;

    public static WorkScheduleDto of(WorkSchedule schedule, long activeAppointments) {
        return new WorkScheduleDto(schedule.getScheduleId(), schedule.getDoctor().getDoctorId(), schedule.getWorkDate(),
                schedule.getStartTime(), schedule.getEndTime(), schedule.getStatus(), schedule.getNote(),
                activeAppointments);
    }
}
