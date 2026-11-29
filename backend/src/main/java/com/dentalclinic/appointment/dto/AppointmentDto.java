package com.dentalclinic.appointment.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import com.dentalclinic.appointment.entity.Appointment;

@Getter
@AllArgsConstructor
public class AppointmentDto {
    private final Integer appointmentId;
    private final Integer patientId;
    private final String patientName;
    private final Integer doctorId;
    private final String doctorName;
    private final LocalDate appointmentDate;
    private final LocalTime appointmentTime;
    private final String status;
    private final String reason;
    private final List<String> services;
    // BR-26: bệnh nhân còn hủy được (đang da_dat và chưa tới giờ hẹn)
    private final boolean cancellable;

    // Cần appointment đã nạp sẵn người khám, buổi làm việc và bác sĩ
    public static AppointmentDto from(Appointment appointment, List<String> services, boolean cancellable) {
        return new AppointmentDto(appointment.getAppointmentId(), appointment.getPatient().getPatientId(),
                appointment.getPatient().getFullName(), appointment.getWorkSchedule().getDoctor().getDoctorId(),
                appointment.getWorkSchedule().getDoctor().getFullName(), appointment.getWorkSchedule().getWorkDate(),
                appointment.getAppointmentTime(), appointment.getStatus().name(), appointment.getReason(), services,
                cancellable);
    }
}
