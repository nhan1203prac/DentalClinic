package com.dentalclinic.treatment.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import com.dentalclinic.appointment.dto.AffectedBookingDto;

// Lộ trình sau thay đổi và các lịch hẹn chưa khám bị ảnh hưởng để người xử lý báo và hủy
@Getter
@AllArgsConstructor
public class PlanChangeDto {
    private final PlanDto plan;
    // Rỗng nghĩa là thay đổi không ảnh hưởng lịch nào
    private final List<AffectedBookingDto> affectedAppointments;
}
