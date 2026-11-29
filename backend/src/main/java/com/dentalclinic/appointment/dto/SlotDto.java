package com.dentalclinic.appointment.dto;

import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Một khung khám: gio là giờ bắt đầu, trong = false khi đã có lịch hẹn còn hiệu lực
@Getter
@AllArgsConstructor
public class SlotDto {
    private final LocalTime time;
    private final boolean available;
}
