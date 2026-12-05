package com.dentalclinic.appointment.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.appointment.dto.AffectedBookingDto;
import com.dentalclinic.appointment.dto.StaffCancelRequest;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ClinicProperties;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
import com.dentalclinic.notification.repository.NotificationRepository;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;

// Nhân viên hủy lịch do bác sĩ nghỉ hoặc đổi giờ (BR-15), kèm thông báo cho người đặt (BR-50, BR-51)
@Service
@RequiredArgsConstructor
public class StaffCancellationService {
    private static final List<AppointmentStatus> CANCELLABLE =
            List.of(AppointmentStatus.da_dat, AppointmentStatus.da_den);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AppointmentRepository appointmentRepository;
    private final WorkScheduleRepository workScheduleRepository;
    private final NotificationRepository notificationRepository;
    private final ClinicProperties clinicProperties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<AffectedBookingDto> listAffected() {
        return appointmentRepository.findFrom(LocalDate.now(clock), CANCELLABLE).stream()
                .filter(this::isAffected)
                .map(AffectedBookingDto::of)
                .toList();
    }

    // Đổi trạng thái và tạo thông báo trong cùng transaction. Khóa buổi làm việc để không đụng với tiếp nhận
    // hoặc bắt đầu khám đang diễn ra; READ_COMMITTED để đọc được thay đổi vừa commit sau khi lấy khóa.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AffectedBookingDto cancel(Integer appointmentId, StaffCancelRequest request) {
        workScheduleRepository.lockByAppointment(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        Appointment appointment = appointmentRepository.findDetailById(appointmentId)
                .orElseThrow(() -> new AppException(ResponseCode.APPOINTMENT_NOT_FOUND));
        if (!CANCELLABLE.contains(appointment.getStatus())
                || appointment.getWorkSchedule().getWorkDate().isBefore(LocalDate.now(clock))
                || !isAffected(appointment)) {
            throw new AppException(ResponseCode.APPOINTMENT_NOT_AFFECTED);
        }
        appointment.setStatus(AppointmentStatus.da_huy);

        Notification notification = new Notification();
        notification.setAppointment(appointment);
        notification.setNotificationType(NotificationType.huy_lich);
        notification.setContent(content(appointment, request == null ? null : request.getMessage()));
        notificationRepository.save(notification);
        return AffectedBookingDto.of(appointment);
    }

    private boolean isAffected(Appointment appointment) {
        return !appointment.getWorkSchedule().covers(appointment.getAppointmentTime(), clinicProperties.getSlotMinutes());
    }

    private static String content(Appointment a, String message) {
        String text = "Lịch khám của %s lúc %s ngày %s với bác sĩ %s đã bị hủy do lịch làm việc của bác sĩ thay đổi. "
                .formatted(a.getPatient().getFullName(), a.getAppointmentTime().format(TIME),
                        a.getWorkSchedule().getWorkDate().format(DATE), a.getWorkSchedule().getDoctor().getFullName())
                + "Vui lòng đặt lại lịch khác.";
        return message == null || message.isBlank() ? text : text + " Lời nhắn từ phòng khám: " + message.trim();
    }
}
