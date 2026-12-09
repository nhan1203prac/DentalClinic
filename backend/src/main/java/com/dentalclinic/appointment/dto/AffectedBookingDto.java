package com.dentalclinic.appointment.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import com.dentalclinic.appointment.entity.Appointment;

// Một lịch hẹn cần nhân viên hủy vì buổi làm việc đã nghỉ hoặc đổi giờ
@Getter
@AllArgsConstructor
public class AffectedBookingDto {
    private final Integer appointmentId;
    private final LocalDate appointmentDate;
    private final LocalTime appointmentTime;
    private final String status;
    private final String reason;
    private final Integer patientId;
    private final String patientName;
    // Số điện thoại nằm ở tài khoản đặt lịch (BR-02)
    private final String phone;
    private final Integer doctorId;
    private final String doctorName;
    private final String scheduleStatus;
    private final LocalTime scheduleStartTime;
    private final LocalTime scheduleEndTime;
    // Vì sao cần hủy: lich_lam_viec (bác sĩ nghỉ hoặc đổi giờ) hoặc lo_trinh (bước bị hủy, lộ trình đã dừng)
    private final String cause;

    // Cần appointment đã nạp sẵn người khám, tài khoản, buổi làm việc và bác sĩ
    public static AffectedBookingDto of(Appointment a, String cause) {
        var schedule = a.getWorkSchedule();
        var patient = a.getPatient();
        return new AffectedBookingDto(a.getAppointmentId(), schedule.getWorkDate(), a.getAppointmentTime(),
                a.getStatus().name(), a.getReason(), patient.getPatientId(), patient.getFullName(),
                patient.getAccount().getPhone(), schedule.getDoctor().getDoctorId(), schedule.getDoctor().getFullName(),
                schedule.getStatus().name(), schedule.getStartTime(), schedule.getEndTime(), cause);
    }
}
