package com.dentalclinic.treatment.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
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
    // Lịch còn giữ bước; đã hủy, vắng mặt hay đã khám xong mà bước chưa làm thì vẫn phải nhắc
    private static final List<AppointmentStatus> HOLDING =
            List.of(AppointmentStatus.da_dat, AppointmentStatus.da_den, AppointmentStatus.dang_kham);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TreatmentStepRepository stepRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final NotificationRepository notificationRepository;

    // Chạy lại nhiều lần trong ngày không sinh trùng. Bước đã hủy, lộ trình tạm dừng hoặc hoàn thành không nhắc
    @Transactional
    public int sendReminders(LocalDate today) {
        int sent = 0;
        for (TreatmentStep step : stepRepository.findDue(StepStatus.chua_thuc_hien, PlanStatus.dang_thuc_hien,
                today, today.plusDays(REMIND_DAYS))) {
            if (hasAppointment(step, today) || remindedRecently(step, today)) {
                continue;
            }
            Notification notification = new Notification();
            notification.setStep(step);
            notification.setNotificationType(NotificationType.nhac_tai_kham);
            notification.setContent(content(step));
            notificationRepository.save(notification);
            sent++;
        }
        return sent;
    }

    private boolean hasAppointment(TreatmentStep step, LocalDate today) {
        return appointmentDetailRepository
                .existsByStep_StepIdAndAppointment_StatusInAndAppointment_WorkSchedule_WorkDateGreaterThanEqual(
                        step.getStepId(), HOLDING, today);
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
