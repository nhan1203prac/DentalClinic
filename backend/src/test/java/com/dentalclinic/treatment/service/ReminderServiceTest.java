package com.dentalclinic.treatment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
import com.dentalclinic.notification.repository.NotificationRepository;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.treatment.repository.TreatmentStepRepository;

// BR-43
class ReminderServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    private AppointmentDetailRepository detailRepository;
    private NotificationRepository notificationRepository;
    private ReminderService service;
    private TreatmentStep step;

    @BeforeEach
    void setUp() {
        TreatmentStepRepository stepRepository = mock(TreatmentStepRepository.class);
        detailRepository = mock(AppointmentDetailRepository.class);
        notificationRepository = mock(NotificationRepository.class);
        service = new ReminderService(stepRepository, detailRepository, notificationRepository);
        Patient patient = new Patient();
        patient.setFullName("Trần Bình");
        TreatmentPlan plan = new TreatmentPlan();
        plan.setPatient(patient);
        plan.setPlanName("Điều trị tủy");
        step = new TreatmentStep();
        step.setStepId(3);
        step.setTreatmentPlan(plan);
        step.setContent("Trám bít");
        step.setPlannedDate(LocalDate.of(2026, 12, 12));
        when(stepRepository.findDue(StepStatus.chua_thuc_hien, PlanStatus.dang_thuc_hien, TODAY, TODAY.plusDays(3)))
                .thenReturn(List.of(step));
    }

    @Test
    void createsReminderForDueStep() {
        assertEquals(1, service.sendReminders(TODAY));

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(saved.capture());
        assertEquals(NotificationType.nhac_tai_kham, saved.getValue().getNotificationType());
        assertEquals(step, saved.getValue().getStep());
        assertEquals("Nhắc tái khám: Trần Bình có bước \"Trám bít\" (lộ trình Điều trị tủy) dự kiến ngày "
                + "12/12/2026. Vui lòng đặt lịch tái khám.", saved.getValue().getContent());
    }

    @Test
    void skipsStepRemindedInTheLastThreeDays() {
        // chỉ tính thông báo từ đầu ngày hôm kia: nhắc 3 ngày trước thì được nhắc lại
        when(notificationRepository.existsByStep_StepIdAndNotificationTypeAndSentAtGreaterThanEqual(
                3, NotificationType.nhac_tai_kham, TODAY.minusDays(2).atStartOfDay())).thenReturn(true);

        assertEquals(0, service.sendReminders(TODAY));
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void skipsStepThatAlreadyHasAnAppointment() {
        when(detailRepository.existsByStep_StepIdAndAppointment_StatusInAndAppointment_WorkSchedule_WorkDateGreaterThanEqual(
                anyInt(), any(), any())).thenReturn(true);

        assertEquals(0, service.sendReminders(TODAY));
        verify(notificationRepository, never()).save(any());
    }
}
