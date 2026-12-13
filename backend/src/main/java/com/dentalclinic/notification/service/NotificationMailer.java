package com.dentalclinic.notification.service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
import com.dentalclinic.notification.event.NotificationCreatedEvent;
import com.dentalclinic.notification.repository.NotificationRepository;
import com.dentalclinic.patient.entity.Patient;

// Gửi thêm email cho thông báo hủy lịch và nhắc tái khám tới email của tài khoản (BR-02).
// Thông báo trong ứng dụng vẫn là nguồn chính: lỗi gửi chỉ ghi log, không ảnh hưởng nghiệp vụ.
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationMailer {
    private final NotificationRepository notificationRepository;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final MailProperties properties;

    // Chạy sau khi giao dịch tạo thông báo đã commit, trên luồng riêng
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void onCreated(NotificationCreatedEvent event) {
        if (!properties.isEnabled()) {
            return;
        }
        notificationRepository.findById(event.notificationId()).ifPresent(this::send);
    }

    // Trả true khi đã gửi; không có email hoặc chưa cấu hình thì bỏ qua
    boolean send(Notification notification) {
        JavaMailSender sender = mailSender.getIfAvailable();
        Patient patient = patientOf(notification);
        String to = patient.getAccount().getEmail();
        if (sender == null || to == null || to.isBlank()) {
            log.debug("Bỏ qua email thông báo {}: chưa cấu hình gửi thư hoặc tài khoản không có email",
                    notification.getNotificationId());
            return false;
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            if (!properties.getFrom().isBlank()) {
                helper.setFrom(properties.getFrom());
            }
            helper.setTo(to.trim());
            helper.setSubject(subject(notification));
            helper.setText(body(notification), false);
            sender.send(message);
            log.info("Đã gửi email thông báo {}", notification.getNotificationId());
            return true;
        } catch (Exception e) {
            // Thông báo trong ứng dụng đã có; bệnh nhân vẫn thấy khi đăng nhập
            log.warn("Gửi email thông báo {} thất bại: {}", notification.getNotificationId(), e.getMessage());
            return false;
        }
    }

    static String subject(Notification n) {
        return switch (n.getNotificationType()) {
            case nhac_tai_kham -> "[Phòng khám nha khoa] Nhắc tái khám";
            case dat_lich -> "[Phòng khám nha khoa] Xác nhận đặt lịch khám";
            case huy_lich -> "[Phòng khám nha khoa] Lịch khám đã bị hủy";
        };
    }

    String body(Notification n) {
        String base = properties.getBaseUrl().replaceAll("/+$", "");
        return switch (n.getNotificationType()) {
            case nhac_tai_kham -> n.getContent() + "\n\nĐặt lịch tại: "
                    + (n.getStep() != null ? base + "/app/dat-lich?buoc=" + n.getStep().getStepId() : base + "/app/dat-lich")
                    + "\n\nPhòng khám nha khoa";
            case dat_lich -> n.getContent() + "\n\nXem lịch khám của bạn tại: " + base + "/app/lich-kham?lich="
                    + n.getAppointment().getAppointmentId()
                    + "\n\nPhòng khám nha khoa";
            case huy_lich -> n.getContent() + "\n\nĐặt lịch tại: " + base + "/app/dat-lich?nguoi="
                    + patientOf(n).getPatientId() + "\n\nPhòng khám nha khoa";
        };
    }

    // Hủy lịch có lịch hẹn, nhắc tái khám có bước (BR-50)
    private static Patient patientOf(Notification n) {
        return n.getAppointment() != null ? n.getAppointment().getPatient() : n.getStep().getTreatmentPlan().getPatient();
    }
}
