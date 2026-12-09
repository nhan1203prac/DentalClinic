package com.dentalclinic.notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentType;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
import com.dentalclinic.notification.event.NotificationCreatedEvent;
import com.dentalclinic.notification.repository.NotificationRepository;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.schedule.entity.WorkSchedule;

// BR-50
class BookingNotifierTest {
    private static Appointment appointment(AppointmentType type) {
        Doctor doctor = new Doctor();
        doctor.setFullName("Lê An");
        WorkSchedule schedule = new WorkSchedule();
        schedule.setDoctor(doctor);
        schedule.setWorkDate(LocalDate.of(2026, 12, 11));
        Patient patient = new Patient();
        patient.setFullName("Trần Bình");
        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setWorkSchedule(schedule);
        appointment.setAppointmentTime(LocalTime.of(9, 30));
        appointment.setAppointmentType(type);
        return appointment;
    }

    @Test
    void savesConfirmationAndPublishesEvent() {
        NotificationRepository repository = mock(NotificationRepository.class);
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        Appointment appointment = appointment(AppointmentType.kham_moi);

        new BookingNotifier(repository, publisher).bookingConfirmed(appointment, List.of("Lấy cao răng", "Trám răng"));

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(repository).save(saved.capture());
        assertEquals(NotificationType.dat_lich, saved.getValue().getNotificationType());
        assertEquals(appointment, saved.getValue().getAppointment());
        assertEquals("Đã đặt lịch khám cho Trần Bình lúc 09:30 ngày 11/12/2026 với bác sĩ Lê An. "
                + "Dịch vụ: Lấy cao răng, Trám răng.", saved.getValue().getContent());
        verify(publisher).publishEvent(any(NotificationCreatedEvent.class));
    }

    @Test
    void describesReExamAndOmitsEmptyServices() {
        assertEquals("Đã đặt lịch tái khám cho Trần Bình lúc 09:30 ngày 11/12/2026 với bác sĩ Lê An.",
                BookingNotifier.content(appointment(AppointmentType.tai_kham), List.of()));
    }
}
