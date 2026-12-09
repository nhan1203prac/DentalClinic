package com.dentalclinic.notification.service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentType;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
import com.dentalclinic.notification.event.NotificationCreatedEvent;
import com.dentalclinic.notification.repository.NotificationRepository;

// Thông báo xác nhận đặt lịch (BR-50): hiện trong chuông và gửi thêm email tới tài khoản đặt lịch
@Component
@RequiredArgsConstructor
public class BookingNotifier {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    // Gọi trong giao dịch đặt lịch; appointment cần đã nạp người khám, buổi làm việc và bác sĩ
    public void bookingConfirmed(Appointment appointment, List<String> serviceNames) {
        Notification notification = new Notification();
        notification.setAppointment(appointment);
        notification.setNotificationType(NotificationType.dat_lich);
        notification.setContent(content(appointment, serviceNames));
        notificationRepository.save(notification);
        eventPublisher.publishEvent(new NotificationCreatedEvent(notification.getNotificationId()));
    }

    static String content(Appointment a, List<String> serviceNames) {
        String kind = a.getAppointmentType() == AppointmentType.tai_kham ? "lịch tái khám" : "lịch khám";
        String text = "Đã đặt %s cho %s lúc %s ngày %s với bác sĩ %s."
                .formatted(kind, a.getPatient().getFullName(), a.getAppointmentTime().format(TIME),
                        a.getWorkSchedule().getWorkDate().format(DATE), a.getWorkSchedule().getDoctor().getFullName());
        return serviceNames.isEmpty() ? text : text + " Dịch vụ: " + String.join(", ", serviceNames) + ".";
    }
}
