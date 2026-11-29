package com.dentalclinic.examination.dto;

import com.dentalclinic.appointment.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class StatusChangeRequest {
    @NotNull(message = "Chưa chọn trạng thái")
    private AppointmentStatus status;
}
