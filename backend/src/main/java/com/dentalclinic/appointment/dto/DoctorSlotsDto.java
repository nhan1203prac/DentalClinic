package com.dentalclinic.appointment.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Các khung khám của một bác sĩ trong ngày được hỏi
@Getter
@AllArgsConstructor
public class DoctorSlotsDto {
    private final Integer doctorId;
    private final String fullName;
    private final Integer scheduleId;
    private final List<SlotDto> slots;
}
