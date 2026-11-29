package com.dentalclinic.schedule.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ScheduleChangeDto {
    private final WorkScheduleDto schedule;
    // Rỗng nghĩa là đổi lịch không ảnh hưởng ai
    private final List<AffectedAppointmentDto> affectedAppointments;
}
