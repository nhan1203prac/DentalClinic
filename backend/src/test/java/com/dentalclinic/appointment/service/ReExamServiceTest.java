package com.dentalclinic.appointment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.appointment.dto.ReExamRequest;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.entity.AppointmentType;
import com.dentalclinic.appointment.entity.DetailStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.catalog.entity.ServiceStatus;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.notification.service.BookingNotifier;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.schedule.repository.WorkScheduleRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.treatment.repository.TreatmentStepRepository;
import com.dentalclinic.treatment.service.StepProgressService;

// BR-44
class ReExamServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final UserPrincipal OWNER = new UserPrincipal(10, "bn", "benh_nhan", true);

    private StepProgressService stepProgressService;
    private BookingService bookingService;
    private BookingNotifier bookingNotifier;
    private AppointmentRepository appointmentRepository;
    private AppointmentDetailRepository detailRepository;
    private ReExamService service;
    private TreatmentStep step;
    private WorkSchedule schedule;

    @BeforeEach
    void setUp() {
        TreatmentStepRepository stepRepository = mock(TreatmentStepRepository.class);
        stepProgressService = mock(StepProgressService.class);
        WorkScheduleRepository workScheduleRepository = mock(WorkScheduleRepository.class);
        appointmentRepository = mock(AppointmentRepository.class);
        detailRepository = mock(AppointmentDetailRepository.class);
        bookingService = mock(BookingService.class);
        bookingNotifier = mock(BookingNotifier.class);
        service = new ReExamService(stepRepository, stepProgressService, workScheduleRepository, appointmentRepository,
                detailRepository, bookingService, Clock.fixed(TODAY.atTime(9, 0).atZone(ZONE).toInstant(), ZONE),
                bookingNotifier);

        Account account = new Account();
        account.setAccountId(10);
        Patient patient = new Patient();
        patient.setPatientId(5);
        patient.setFullName("Trần Bình");
        patient.setAccount(account);
        Doctor doctor = new Doctor();
        doctor.setDoctorId(1);
        TreatmentPlan plan = new TreatmentPlan();
        plan.setPatient(patient);
        plan.setDoctor(doctor);
        DentalService dentalService = new DentalService();
        dentalService.setServiceId(2);
        dentalService.setServiceName("Trám răng");
        dentalService.setStatus(ServiceStatus.kich_hoat);
        step = new TreatmentStep();
        step.setStepId(3);
        step.setTreatmentPlan(plan);
        step.setDentalService(dentalService);
        step.setContent("Trám bít ống tủy");
        schedule = new WorkSchedule();
        schedule.setWorkDate(TODAY.plusDays(2));

        when(stepRepository.findWithLockByStepId(3)).thenReturn(Optional.of(step));
        when(stepProgressService.isNextPending(step)).thenReturn(true);
        when(workScheduleRepository.findById(7)).thenReturn(Optional.of(schedule));
    }

    private static ReExamRequest request() {
        ReExamRequest request = new ReExamRequest();
        request.setStepId(3);
        request.setScheduleId(7);
        request.setAppointmentTime(LocalTime.of(9, 0));
        return request;
    }

    private ResponseCode codeOf(UserPrincipal user) {
        return assertThrows(AppException.class, () -> service.book(request(), user)).getResponseCode();
    }

    @Test
    void booksReExamLinkedToStep() {
        when(stepProgressService.hasActiveAppointment(3, TODAY)).thenReturn(false);
        // doctor của buổi được chọn có thể khác bác sĩ lập lộ trình
        Doctor other = new Doctor();
        other.setDoctorId(9);
        schedule.setDoctor(other);

        var result = service.book(request(), OWNER);

        ArgumentCaptor<Appointment> appointment = ArgumentCaptor.forClass(Appointment.class);
        verify(bookingService).saveAppointment(appointment.capture());
        assertEquals(AppointmentType.tai_kham, appointment.getValue().getAppointmentType());
        assertEquals(AppointmentStatus.da_dat, appointment.getValue().getStatus());
        assertEquals("Tái khám: Trám bít ống tủy", result.getReason());
        ArgumentCaptor<AppointmentDetail> detail = ArgumentCaptor.forClass(AppointmentDetail.class);
        verify(detailRepository).save(detail.capture());
        assertEquals(step, detail.getValue().getStep());
        assertEquals(DetailStatus.dang_ky, detail.getValue().getStatus());
        assertEquals("Trám răng", detail.getValue().getDentalService().getServiceName());
        verify(bookingNotifier).bookingConfirmed(appointment.getValue(), List.of("Trám răng"));
    }

    @Test
    void refusesStepWhileAnEarlierOneIsPending() {
        when(stepProgressService.isNextPending(step)).thenReturn(false);

        assertEquals(ResponseCode.STEP_NOT_AVAILABLE, codeOf(OWNER));
        verify(bookingService, never()).saveAppointment(any());
    }

    @Test
    void hidesStepOfAnotherAccount() {
        assertEquals(ResponseCode.STEP_NOT_FOUND, codeOf(new UserPrincipal(99, "x", "benh_nhan", true)));
        verify(bookingService, never()).saveAppointment(any());
    }

    @Test
    void refusesStepThatCannotBeBooked() {
        step.setStatus(StepStatus.da_thuc_hien);
        assertEquals(ResponseCode.STEP_NOT_AVAILABLE, codeOf(OWNER));
        step.setStatus(StepStatus.chua_thuc_hien);
        step.getTreatmentPlan().setStatus(PlanStatus.tam_dung);
        assertEquals(ResponseCode.STEP_NOT_AVAILABLE, codeOf(OWNER));
        step.getTreatmentPlan().setStatus(PlanStatus.dang_thuc_hien);
        when(stepProgressService.hasActiveAppointment(3, TODAY)).thenReturn(true);
        assertEquals(ResponseCode.STEP_NOT_AVAILABLE, codeOf(OWNER));
        when(stepProgressService.hasActiveAppointment(3, TODAY)).thenReturn(false);
        step.getDentalService().setStatus(ServiceStatus.ngung);
        assertEquals(ResponseCode.STEP_NOT_AVAILABLE, codeOf(OWNER));
        verify(bookingService, never()).saveAppointment(any());
    }

    @Test
    void refusesWhenPatientAlreadyHasAppointmentAtThatTime() {
        when(appointmentRepository.countActiveAt(eq(5), eq(schedule.getWorkDate()), eq(LocalTime.of(9, 0)), any()))
                .thenReturn(1L);

        assertEquals(ResponseCode.PATIENT_TIME_CONFLICT, codeOf(OWNER));
        verify(bookingService, never()).saveAppointment(any());
    }
}
