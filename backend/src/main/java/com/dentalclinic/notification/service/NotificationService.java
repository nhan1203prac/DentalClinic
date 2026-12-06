package com.dentalclinic.notification.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.notification.dto.NotificationDto;
import com.dentalclinic.notification.dto.NotificationListDto;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.repository.NotificationRepository;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.repository.PatientRepository;
import com.dentalclinic.security.UserPrincipal;

// Thông báo của bệnh nhân: hủy lịch và nhắc tái khám (BR-50, BR-51)
@Service
@RequiredArgsConstructor
public class NotificationService {
    private static final int LIMIT = 50;

    private final NotificationRepository notificationRepository;
    private final PatientRepository patientRepository;

    @Transactional(readOnly = true)
    public NotificationListDto list(UserPrincipal user) {
        List<Integer> patientIds = patientIdsOf(user);
        if (patientIds.isEmpty()) {
            return new NotificationListDto(0, List.of());
        }
        List<NotificationDto> items = notificationRepository.findOfPatients(patientIds, PageRequest.of(0, LIMIT)).stream()
                .map(NotificationService::toDto)
                .toList();
        return new NotificationListDto(notificationRepository.countUnreadOfPatients(patientIds), items);
    }

    // Đánh dấu lại thông báo đã đọc không báo lỗi. Thông báo của tài khoản khác báo "không tìm thấy"
    @Transactional
    public NotificationDto markRead(Integer notificationId, UserPrincipal user) {
        Notification notification = notificationRepository.findById(notificationId)
                .filter(n -> patientIdsOf(user).contains(patientOf(n).getPatientId()))
                .orElseThrow(() -> new AppException(ResponseCode.NOTIFICATION_NOT_FOUND));
        notification.setRead(true);
        return toDto(notification);
    }

    @Transactional
    public int markAllRead(UserPrincipal user) {
        List<Integer> patientIds = patientIdsOf(user);
        if (patientIds.isEmpty()) {
            return 0;
        }
        List<Notification> unread = notificationRepository.findUnreadOfPatients(patientIds);
        unread.forEach(n -> n.setRead(true));
        return unread.size();
    }

    private List<Integer> patientIdsOf(UserPrincipal user) {
        return patientRepository.findByAccount_AccountIdOrderByPatientId(user.getAccountId()).stream()
                .map(Patient::getPatientId)
                .toList();
    }

    // Hủy lịch có lịch hẹn, nhắc tái khám có bước (BR-50)
    private static Patient patientOf(Notification n) {
        return n.getAppointment() != null ? n.getAppointment().getPatient() : n.getStep().getTreatmentPlan().getPatient();
    }

    private static NotificationDto toDto(Notification n) {
        Patient patient = patientOf(n);
        return new NotificationDto(n.getNotificationId(), n.getNotificationType().name(), n.getContent(),
                Boolean.TRUE.equals(n.getRead()), n.getSentAt(), patient.getPatientId(), patient.getFullName(),
                n.getAppointment() == null ? null : n.getAppointment().getAppointmentId(),
                n.getStep() == null ? null : n.getStep().getStepId());
    }
}
