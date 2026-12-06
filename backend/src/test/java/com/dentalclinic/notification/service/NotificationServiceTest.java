package com.dentalclinic.notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
import com.dentalclinic.notification.repository.NotificationRepository;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.repository.PatientRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;

// BR-50, BR-51
class NotificationServiceTest {
    private static final UserPrincipal OWNER = new UserPrincipal(10, "bn", "benh_nhan", true);

    private NotificationRepository notificationRepository;
    private NotificationService service;
    private Notification cancelled;
    private Notification reminder;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        PatientRepository patientRepository = mock(PatientRepository.class);
        service = new NotificationService(notificationRepository, patientRepository);

        Patient mine = patient(5, "Trần Bình");
        Patient other = patient(6, "Người lạ");
        when(patientRepository.findByAccount_AccountIdOrderByPatientId(10)).thenReturn(List.of(mine));
        when(patientRepository.findByAccount_AccountIdOrderByPatientId(11)).thenReturn(List.of(other));

        Appointment appointment = new Appointment();
        appointment.setAppointmentId(1);
        appointment.setPatient(mine);
        cancelled = new Notification();
        cancelled.setNotificationId(1);
        cancelled.setNotificationType(NotificationType.huy_lich);
        cancelled.setAppointment(appointment);
        cancelled.setContent("hủy");

        TreatmentPlan plan = new TreatmentPlan();
        plan.setPatient(mine);
        TreatmentStep step = new TreatmentStep();
        step.setStepId(3);
        step.setTreatmentPlan(plan);
        reminder = new Notification();
        reminder.setNotificationId(2);
        reminder.setNotificationType(NotificationType.nhac_tai_kham);
        reminder.setStep(step);
        reminder.setContent("nhắc");

        when(notificationRepository.findById(1)).thenReturn(Optional.of(cancelled));
        when(notificationRepository.findById(2)).thenReturn(Optional.of(reminder));
    }

    private static Patient patient(int id, String name) {
        Patient patient = new Patient();
        patient.setPatientId(id);
        patient.setFullName(name);
        return patient;
    }

    @Test
    void listsWithTargetsAndUnreadCount() {
        when(notificationRepository.findOfPatients(any(), any())).thenReturn(List.of(reminder, cancelled));
        when(notificationRepository.countUnreadOfPatients(any())).thenReturn(2L);

        var result = service.list(OWNER);

        assertEquals(2, result.getUnreadCount());
        assertEquals(3, result.getItems().get(0).getStepId());
        assertEquals(1, result.getItems().get(1).getAppointmentId());
        assertEquals("Trần Bình", result.getItems().get(0).getPatientName());
    }

    @Test
    void accountWithoutPatientsSeesNothing() {
        assertEquals(0, service.list(new UserPrincipal(12, "x", "benh_nhan", true)).getItems().size());
        assertEquals(0, service.markAllRead(new UserPrincipal(12, "x", "benh_nhan", true)));
    }

    @Test
    void marksReadTwiceWithoutError() {
        assertTrue(service.markRead(1, OWNER).isRead());
        assertTrue(service.markRead(1, OWNER).isRead());
        assertTrue(service.markRead(2, OWNER).isRead());
    }

    @Test
    void hidesNotificationOfAnotherAccount() {
        UserPrincipal stranger = new UserPrincipal(11, "bn2", "benh_nhan", true);

        assertEquals(ResponseCode.NOTIFICATION_NOT_FOUND,
                assertThrows(AppException.class, () -> service.markRead(1, stranger)).getResponseCode());
        assertEquals(ResponseCode.NOTIFICATION_NOT_FOUND,
                assertThrows(AppException.class, () -> service.markRead(404, OWNER)).getResponseCode());
        assertFalse(Boolean.TRUE.equals(cancelled.getRead()));
    }

    @Test
    void marksAllUnreadAsRead() {
        when(notificationRepository.findUnreadOfPatients(any())).thenReturn(List.of(cancelled, reminder));

        assertEquals(2, service.markAllRead(OWNER));
        assertTrue(cancelled.getRead() && reminder.getRead());
    }
}
