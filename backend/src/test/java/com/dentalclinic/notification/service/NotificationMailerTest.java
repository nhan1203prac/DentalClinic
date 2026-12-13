package com.dentalclinic.notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.Optional;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;
import com.dentalclinic.notification.event.NotificationCreatedEvent;
import com.dentalclinic.notification.repository.NotificationRepository;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;

// BR-02, BR-50: email chỉ là kênh phụ của thông báo
class NotificationMailerTest {
    private NotificationRepository notificationRepository;
    private JavaMailSender sender;
    private ObjectProvider<JavaMailSender> provider;
    private MailProperties properties;
    private NotificationMailer mailer;
    private Account account;
    private Notification reminder;
    private Notification cancelled;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        sender = mock(JavaMailSender.class);
        provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        when(sender.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
        properties = new MailProperties();
        properties.setEnabled(true);
        properties.setBaseUrl("http://localhost:5173/");
        mailer = new NotificationMailer(notificationRepository, provider, properties);

        account = new Account();
        account.setEmail("bn@example.com");
        Patient patient = new Patient();
        patient.setAccount(account);
        patient.setPatientId(4);

        TreatmentPlan plan = new TreatmentPlan();
        plan.setPatient(patient);
        TreatmentStep step = new TreatmentStep();
        step.setStepId(7);
        step.setTreatmentPlan(plan);
        reminder = new Notification();
        reminder.setNotificationId(1);
        reminder.setNotificationType(NotificationType.nhac_tai_kham);
        reminder.setStep(step);
        reminder.setContent("Nhắc tái khám: An");

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setAppointmentId(9);
        cancelled = new Notification();
        cancelled.setNotificationId(2);
        cancelled.setNotificationType(NotificationType.huy_lich);
        cancelled.setAppointment(appointment);
        cancelled.setContent("Lịch khám đã bị hủy");
    }

    @Test
    void sendsReminderWithLinkToTheStep() throws Exception {
        assertTrue(mailer.send(reminder));

        ArgumentCaptor<MimeMessage> message = ArgumentCaptor.forClass(MimeMessage.class);
        verify(sender).send(message.capture());
        assertEquals("bn@example.com", message.getValue().getAllRecipients()[0].toString());
        assertEquals("[Phòng khám nha khoa] Nhắc tái khám", message.getValue().getSubject());
        assertTrue(mailer.body(reminder).contains("http://localhost:5173/app/dat-lich?buoc=7"));
        assertTrue(mailer.body(cancelled).contains("http://localhost:5173/app/dat-lich?nguoi=4\n"));
    }

    @Test
    void bookingConfirmationLinksToMyAppointments() {
        Notification booked = new Notification();
        booked.setNotificationType(NotificationType.dat_lich);
        booked.setAppointment(cancelled.getAppointment());
        booked.setContent("Đã đặt lịch khám");

        assertEquals("[Phòng khám nha khoa] Xác nhận đặt lịch khám", NotificationMailer.subject(booked));
        assertTrue(mailer.body(booked).contains("http://localhost:5173/app/lich-kham?lich=9"));
    }

    @Test
    void skipsAccountWithoutEmailOrWithoutMailConfig() {
        account.setEmail("  ");
        assertFalse(mailer.send(cancelled));
        account.setEmail(null);
        assertFalse(mailer.send(cancelled));
        account.setEmail("bn@example.com");
        when(provider.getIfAvailable()).thenReturn(null);
        assertFalse(mailer.send(cancelled));
        verify(sender, never()).send(any(MimeMessage.class));
    }

    @Test
    void sendFailureIsSwallowed() {
        doThrow(new MailSendException("smtp down")).when(sender).send(any(MimeMessage.class));

        assertFalse(mailer.send(reminder));
    }

    @Test
    void listenerDoesNothingWhenDisabled() {
        properties.setEnabled(false);

        mailer.onCreated(new NotificationCreatedEvent(1));

        verify(notificationRepository, never()).findById(any());
        when(notificationRepository.findById(2)).thenReturn(Optional.of(cancelled));
        properties.setEnabled(true);
        mailer.onCreated(new NotificationCreatedEvent(2));
        verify(sender).send(any(MimeMessage.class));
    }
}
