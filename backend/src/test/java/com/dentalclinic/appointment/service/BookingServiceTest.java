package com.dentalclinic.appointment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import com.dentalclinic.notification.service.BookingNotifier;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.repository.PatientRepository;
import com.dentalclinic.patient.repository.MedicalHistoryRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ClinicProperties;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.catalog.entity.ServiceStatus;
import com.dentalclinic.catalog.repository.DentalServiceRepository;
import com.dentalclinic.appointment.dto.NewPatientRequest;
import com.dentalclinic.appointment.dto.BookingRequest;
import com.dentalclinic.appointment.dto.AppointmentDto;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.entity.ScheduleStatus;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.EmploymentStatus;
import com.dentalclinic.account.repository.AccountRepository;

// BR-21 đến BR-25: dùng SlotService thật, chỉ giả các repository
class BookingServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    // "Hôm nay" là thứ Hai 2026-11-23, 09:10
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 23);
    private static final LocalDate TOMORROW = TODAY.plusDays(1);
    private static final UserPrincipal USER = new UserPrincipal(7, "bn", "benh_nhan", true);

    private WorkScheduleRepository workScheduleRepository;
    private AppointmentRepository appointmentRepository;
    private PatientRepository patientRepository;
    private DentalServiceRepository dentalServiceRepository;
    private BookingService service;

    @BeforeEach
    void setUp() {
        workScheduleRepository = mock(WorkScheduleRepository.class);
        appointmentRepository = mock(AppointmentRepository.class);
        patientRepository = mock(PatientRepository.class);
        dentalServiceRepository = mock(DentalServiceRepository.class);
        ClinicProperties clinic = new ClinicProperties();
        Clock clock = Clock.fixed(LocalDateTime.of(TODAY, LocalTime.of(9, 10)).atZone(ZONE).toInstant(), ZONE);
        SlotService slotService = new SlotService(workScheduleRepository, appointmentRepository, clinic,
                clock);
        service = new BookingService(workScheduleRepository, appointmentRepository, mock(AppointmentDetailRepository.class),
                patientRepository, mock(MedicalHistoryRepository.class), dentalServiceRepository,
                mock(AccountRepository.class), slotService, clinic, clock, mock(BookingNotifier.class));

        when(appointmentRepository.findBookedTimes(anyInt(), any())).thenReturn(List.of());
        when(appointmentRepository.countActiveAt(anyInt(), any(), any(), any())).thenReturn(0L);
        when(appointmentRepository.saveAndFlush(any(Appointment.class))).thenAnswer(inv -> {
            Appointment saved = inv.getArgument(0);
            saved.setAppointmentId(100);
            return saved;
        });
        when(patientRepository.findById(5)).thenReturn(Optional.of(patient(5, USER.getAccountId())));
    }

    private static Patient patient(int id, int accountId) {
        Account account = new Account();
        account.setAccountId(accountId);
        Patient patient = new Patient();
        patient.setPatientId(id);
        patient.setAccount(account);
        patient.setFullName("Nguyễn Văn A");
        patient.setDateOfBirth(LocalDate.of(1990, 5, 1));
        return patient;
    }

    // Buổi 08:00–12:00 của bác sĩ 1; trả về để test tự đổi ngày/trạng thái
    private WorkSchedule schedule(LocalDate date) {
        Doctor doctor = new Doctor();
        doctor.setDoctorId(1);
        doctor.setFullName("BS A");
        doctor.setEmploymentStatus(EmploymentStatus.dang_lam);
        WorkSchedule schedule = new WorkSchedule();
        schedule.setScheduleId(10);
        schedule.setDoctor(doctor);
        schedule.setWorkDate(date);
        schedule.setStartTime(LocalTime.of(8, 0));
        schedule.setEndTime(LocalTime.of(12, 0));
        schedule.setStatus(ScheduleStatus.lam_viec);
        when(workScheduleRepository.findById(10)).thenReturn(Optional.of(schedule));
        return schedule;
    }

    private static BookingRequest request(String time) {
        BookingRequest request = new BookingRequest();
        request.setPatientId(5);
        request.setScheduleId(10);
        request.setAppointmentTime(LocalTime.parse(time));
        return request;
    }

    private static void assertCode(ResponseCode expected, Runnable action) {
        assertEquals(expected, assertThrows(AppException.class, action::run).getResponseCode());
    }

    @Test
    void booksFreeSlotAsPendingAppointment() {
        schedule(TOMORROW);

        AppointmentDto result = service.book(request("09:00"), USER);

        assertEquals(100, result.getAppointmentId());
        assertEquals("da_dat", result.getStatus());
        assertEquals(LocalTime.of(9, 0), result.getAppointmentTime());
    }

    @Test
    void rejectsTimeOutsideWorkingHours() {
        schedule(TOMORROW);

        assertCode(ResponseCode.INVALID_SLOT, () -> service.book(request("14:00"), USER));
    }

    @Test
    void rejectsLunchBreakTime() {
        WorkSchedule full = schedule(TOMORROW);
        full.setEndTime(LocalTime.of(17, 0));

        assertCode(ResponseCode.INVALID_SLOT, () -> service.book(request("12:00"), USER));
    }

    @Test
    void rejectsTimeNotOnSlotBoundary() {
        schedule(TOMORROW);

        assertCode(ResponseCode.INVALID_SLOT, () -> service.book(request("09:15"), USER));
    }

    @Test
    void rejectsSlotThatAlreadyStartedToday() {
        schedule(TODAY);

        // Bây giờ 09:10 nên 09:00 đã qua
        assertCode(ResponseCode.INVALID_SLOT, () -> service.book(request("09:00"), USER));
    }

    @Test
    void rejectsDayOff() {
        schedule(TOMORROW).setStatus(ScheduleStatus.nghi);

        assertCode(ResponseCode.INVALID_SLOT, () -> service.book(request("09:00"), USER));
    }

    @Test
    void rejectsResignedDoctor() {
        schedule(TOMORROW).getDoctor().setEmploymentStatus(EmploymentStatus.nghi_viec);

        assertCode(ResponseCode.INVALID_SLOT, () -> service.book(request("09:00"), USER));
    }

    @Test
    void rejectsSlotAlreadyBooked() {
        schedule(TOMORROW);
        when(appointmentRepository.findBookedTimes(10, AppointmentStatus.da_huy)).thenReturn(List.of(LocalTime.of(9, 0)));

        assertCode(ResponseCode.SLOT_TAKEN, () -> service.book(request("09:00"), USER));
        verify(appointmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void mapsUniqueConstraintViolationToSlotTaken() {
        // Hai người đặt cùng lúc: kiểm tra ở service qua được nhưng UNIQUE ở DB chặn người sau (BR-21)
        schedule(TOMORROW);
        when(appointmentRepository.saveAndFlush(any(Appointment.class))).thenThrow(new DataIntegrityViolationException("dup"));

        assertCode(ResponseCode.SLOT_TAKEN, () -> service.book(request("09:00"), USER));
    }

    @Test
    void rejectsPatientAlreadyBusyAtThatTime() {
        schedule(TOMORROW);
        when(appointmentRepository.countActiveAt(5, TOMORROW, LocalTime.of(9, 0), AppointmentStatus.da_huy)).thenReturn(1L);

        assertCode(ResponseCode.PATIENT_TIME_CONFLICT, () -> service.book(request("09:00"), USER));
        verify(appointmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsDayBeyondBookingWindow() {
        // Cửa sổ 14 ngày tính cả hôm nay: ngày thứ 14 là TODAY + 13, ngày thứ 15 thì không
        schedule(TODAY.plusDays(13));
        assertEquals(100, service.book(request("09:00"), USER).getAppointmentId());

        schedule(TODAY.plusDays(14));
        assertCode(ResponseCode.BOOKING_OUT_OF_RANGE, () -> service.book(request("09:00"), USER));
    }

    @Test
    void rejectsPastDay() {
        schedule(TODAY.minusDays(1));

        assertCode(ResponseCode.BOOKING_OUT_OF_RANGE, () -> service.book(request("09:00"), USER));
    }

    @Test
    void rejectsPatientOfAnotherAccount() {
        schedule(TOMORROW);
        when(patientRepository.findById(5)).thenReturn(Optional.of(patient(5, 999)));

        assertCode(ResponseCode.PATIENT_NOT_FOUND, () -> service.book(request("09:00"), USER));
    }

    @Test
    void requiresExactlyOneOfExistingOrNewPatient() {
        schedule(TOMORROW);
        BookingRequest neither = request("09:00");
        neither.setPatientId(null);
        BookingRequest both = request("09:00");
        both.setNewPatient(new NewPatientRequest());

        assertCode(ResponseCode.BAD_REQUEST, () -> service.book(neither, USER));
        assertCode(ResponseCode.BAD_REQUEST, () -> service.book(both, USER));
    }

    @Test
    void rejectsDuplicateNewPatient() {
        schedule(TOMORROW);
        NewPatientRequest input = new NewPatientRequest();
        input.setFullName(" Nguyễn Văn A ");
        input.setDateOfBirth(LocalDate.of(1990, 5, 1));
        BookingRequest request = request("09:00");
        request.setPatientId(null);
        request.setNewPatient(input);
        when(patientRepository.existsByAccount_AccountIdAndFullNameAndDateOfBirth(7, "Nguyễn Văn A",
                LocalDate.of(1990, 5, 1))).thenReturn(true);

        assertCode(ResponseCode.PATIENT_DUPLICATE, () -> service.book(request, USER));
        verify(patientRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsInactiveOrUnknownService() {
        schedule(TOMORROW);
        DentalService stopped = new DentalService();
        stopped.setServiceId(3);
        stopped.setServiceName("Đã ngưng");
        stopped.setStatus(ServiceStatus.ngung);
        when(dentalServiceRepository.findAllById(any())).thenReturn(List.of(stopped));
        BookingRequest request = request("09:00");
        request.setServiceIds(List.of(3));

        assertCode(ResponseCode.SERVICE_NOT_FOUND, () -> service.book(request, USER));
        verify(appointmentRepository, never()).saveAndFlush(any());
    }
}
