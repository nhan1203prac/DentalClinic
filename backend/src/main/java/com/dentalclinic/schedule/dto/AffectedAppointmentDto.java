package com.dentalclinic.schedule.dto;

import java.time.LocalTime;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Lịch hẹn không còn nằm trong buổi làm việc sau khi đổi; nhân viên dùng để liên hệ và hủy
@Getter
@AllArgsConstructor
public class AffectedAppointmentDto {
    private final Integer appointmentId;
    private final LocalTime appointmentTime;
    private final AppointmentStatus status;
    private final String reason;
    private final Integer patientId;
    private final String patientName;
    // Số điện thoại nằm ở tài khoản đặt lịch (BR-02)
    private final String phone;

    public static AffectedAppointmentDto of(Appointment appointment) {
        return new AffectedAppointmentDto(appointment.getAppointmentId(), appointment.getAppointmentTime(),
                appointment.getStatus(), appointment.getReason(), appointment.getPatient().getPatientId(),
                appointment.getPatient().getFullName(), appointment.getPatient().getAccount().getPhone());
    }
}
