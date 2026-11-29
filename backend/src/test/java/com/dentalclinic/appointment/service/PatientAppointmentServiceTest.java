package com.dentalclinic.appointment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.appointment.dto.AppointmentDto;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.entity.Account;

// BR-26: bệnh nhân chỉ hủy lịch của mình, đang da_dat, trước giờ hẹn
class PatientAppointmentServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 23);
    private static final UserPrincipal USER = new UserPrincipal(7, "bn", "benh_nhan", true);

    private AppointmentRepository appointmentRepository;
    private AppointmentDetailRepository appointmentDetailRepository;
    private PatientAppointmentService service;

    @BeforeEach
    void setUp() {
        appointmentRepository = mock(AppointmentRepository.class);
        appointmentDetailRepository = mock(AppointmentDetailRepository.class);
        // Bây giờ là 09:10 ngày 23/11
        Clock clock = Clock.fixed(LocalDateTime.of(TODAY, LocalTime.of(9, 10)).atZone(ZONE).toInstant(), ZONE);
        service = new PatientAppointmentService(appointmentRepository, appointmentDetailRepository, clock);
        when(appointmentDetailRepository.findWithServiceByAppointments(List.of(1))).thenReturn(List.of());
    }

    private Appointment appointment(LocalDate date, String time, AppointmentStatus status, int accountId) {
        Account account = new Account();
        account.setAccountId(accountId);
        Patient patient = new Patient();
        patient.setPatientId(5);
        patient.setFullName("Nguyễn Văn A");
        patient.setAccount(account);
        Doctor doctor = new Doctor();
        doctor.setDoctorId(1);
        doctor.setFullName("BS A");
        WorkSchedule schedule = new WorkSchedule();
        schedule.setDoctor(doctor);
        schedule.setWorkDate(date);
        Appointment appointment = new Appointment();
        appointment.setAppointmentId(1);
        appointment.setPatient(patient);
        appointment.setWorkSchedule(schedule);
        appointment.setAppointmentTime(LocalTime.parse(time));
        appointment.setStatus(status);
        when(appointmentRepository.findDetailById(1)).thenReturn(Optional.of(appointment));
        return appointment;
    }

    private void assertNotCancellable(Appointment appointment) {
        AppointmentStatus before = appointment.getStatus();
        AppException e = assertThrows(AppException.class, () -> service.cancel(1, USER));
        assertEquals(ResponseCode.APPOINTMENT_NOT_CANCELLABLE, e.getResponseCode());
        assertEquals(before, appointment.getStatus());
    }

    @Test
    void cancelsFutureBookedAppointmentAndKeepsTheRow() {
        Appointment appointment = appointment(TODAY.plusDays(1), "09:00", AppointmentStatus.da_dat, 7);

        AppointmentDto result = service.cancel(1, USER);

        assertEquals(AppointmentStatus.da_huy, appointment.getStatus());
        assertEquals("da_huy", result.getStatus());
        assertFalse(result.isCancellable());
    }

    @Test
    void cannotCancelAppointmentOfAnotherAccount() {
        Appointment appointment = appointment(TODAY.plusDays(1), "09:00", AppointmentStatus.da_dat, 999);

        AppException e = assertThrows(AppException.class, () -> service.cancel(1, USER));

        assertEquals(ResponseCode.APPOINTMENT_NOT_FOUND, e.getResponseCode());
        assertEquals(AppointmentStatus.da_dat, appointment.getStatus());
    }

    @Test
    void cannotCancelUnknownAppointment() {
        when(appointmentRepository.findDetailById(1)).thenReturn(Optional.empty());

        assertEquals(ResponseCode.APPOINTMENT_NOT_FOUND,
                assertThrows(AppException.class, () -> service.cancel(1, USER)).getResponseCode());
    }

    @Test
    void cannotCancelAlreadyCancelledAppointment() {
        assertNotCancellable(appointment(TODAY.plusDays(1), "09:00", AppointmentStatus.da_huy, 7));
    }

    @Test
    void cannotCancelOnceThePatientHasArrivedOrBeenSeen() {
        for (AppointmentStatus status : List.of(AppointmentStatus.da_den, AppointmentStatus.dang_kham,
                AppointmentStatus.hoan_thanh, AppointmentStatus.vang_mat)) {
            assertNotCancellable(appointment(TODAY.plusDays(1), "09:00", status, 7));
        }
    }

    @Test
    void cannotCancelAfterAppointmentTime() {
        assertNotCancellable(appointment(TODAY, "09:00", AppointmentStatus.da_dat, 7));
        assertNotCancellable(appointment(TODAY.minusDays(1), "15:00", AppointmentStatus.da_dat, 7));
    }

    @Test
    void cannotCancelAtExactlyTheAppointmentTime() {
        assertNotCancellable(appointment(TODAY, "09:10", AppointmentStatus.da_dat, 7));
    }

    @Test
    void canCancelLaterTodayAppointment() {
        assertTrue(service.canCancel(appointment(TODAY, "09:30", AppointmentStatus.da_dat, 7)));
    }
}
