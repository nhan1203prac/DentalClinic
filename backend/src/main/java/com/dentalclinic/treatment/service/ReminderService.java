package com.dentalclinic.treatment.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
import com.dentalclinic.notification.event.NotificationCreatedEvent;
import com.dentalclinic.notification.repository.NotificationRepository;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.treatment.repository.TreatmentStepRepository;

// Nhắc tái khám (BR-43, BR-50)
@Service
@RequiredArgsConstructor
public class ReminderService {
    // Nhắc khi ngày dự kiến còn trong chừng này ngày, và không nhắc lại trước khi đủ chừng này ngày
    private static final int REMIND_DAYS = 3;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TreatmentStepRepository stepRepository;
    private final StepProgressService stepProgressService;
    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    // Chạy lại nhiều lần trong ngày không sinh trùng. Bước đã hủy, lộ trình đã dừng hoặc hoàn thành không nhắc
    @Transactional
    public int sendReminders(LocalDate today) {
        int sent = 0;
        for (TreatmentStep step : stepRepository.findDue(StepStatus.chua_thuc_hien, PlanStatus.dang_thuc_hien,
                today, today.plusDays(REMIND_DAYS))) {
            // bước chưa tới lượt thì bệnh nhân chưa đặt được (BR-44) nên chưa nhắc
            if (!stepProgressService.isNextPending(step)
                    || stepProgressService.hasActiveAppointment(step.getStepId(), today) || remindedRecently(step, today)) {
                continue;
            }
            Notification notification = new Notification();
            notification.setStep(step);
            notification.setNotificationType(NotificationType.nhac_tai_kham);
            notification.setContent(content(step));
            notificationRepository.save(notification);
            eventPublisher.publishEvent(new NotificationCreatedEvent(notification.getNotificationId()));
            sent++;
        }
        return sent;
    }

    // Nhắc ngày D thì sớm nhất ngày D+3 mới nhắc lại
    private boolean remindedRecently(TreatmentStep step, LocalDate today) {
        return notificationRepository.existsByStep_StepIdAndNotificationTypeAndSentAtGreaterThanEqual(
                step.getStepId(), NotificationType.nhac_tai_kham, today.minusDays(REMIND_DAYS - 1).atStartOfDay());
    }

    private static String content(TreatmentStep step) {
        return "Nhắc tái khám: %s có bước \"%s\" (lộ trình %s) dự kiến ngày %s. Vui lòng đặt lịch tái khám."
                .formatted(step.getTreatmentPlan().getPatient().getFullName(), step.getContent(),
                        step.getTreatmentPlan().getPlanName(), step.getPlannedDate().format(DATE));
    }
}
