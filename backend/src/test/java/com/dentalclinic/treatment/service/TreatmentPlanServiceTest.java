package com.dentalclinic.treatment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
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
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.account.repository.DoctorRepository;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.catalog.repository.DentalServiceRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.patient.repository.PatientRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.treatment.dto.PlanCreateRequest;
import com.dentalclinic.treatment.dto.PlanUpdateRequest;
import com.dentalclinic.treatment.dto.StepRequest;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.treatment.repository.TreatmentPlanRepository;
import com.dentalclinic.treatment.repository.TreatmentStepRepository;

// BR-40
class TreatmentPlanServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final UserPrincipal DOCTOR = new UserPrincipal(3, "bs", "bac_si", true);

    private TreatmentStepRepository stepRepository;
    private StepProgressService stepProgressService;
    private AppointmentRepository appointmentRepository;
    private TreatmentPlanService service;
    private TreatmentPlan plan;
    private TreatmentStep step;

    @BeforeEach
    void setUp() {
        TreatmentPlanRepository planRepository = mock(TreatmentPlanRepository.class);
        stepRepository = mock(TreatmentStepRepository.class);
        appointmentRepository = mock(AppointmentRepository.class);
        DoctorRepository doctorRepository = mock(DoctorRepository.class);
        stepProgressService = mock(StepProgressService.class);
        service = new TreatmentPlanService(planRepository, stepRepository, appointmentRepository,
                mock(PatientRepository.class), doctorRepository, mock(DentalServiceRepository.class),
                stepProgressService,
                Clock.fixed(TODAY.atTime(9, 0).atZone(ZONE).toInstant(), ZONE),
                mock(com.dentalclinic.appointment.service.StaffCancellationService.class));

        Patient patient = new Patient();
        patient.setPatientId(5);
        // lộ trình do bác sĩ khác lập
        Doctor author = new Doctor();
        author.setDoctorId(99);
        plan = new TreatmentPlan();
        plan.setPlanId(1);
        plan.setPatient(patient);
        plan.setDoctor(author);
        step = new TreatmentStep();
        step.setStepId(3);
        step.setTreatmentPlan(plan);
        step.setStepOrder(2);
        step.setContent("cũ");

        when(appointmentRepository.existsByPatient_PatientIdAndWorkSchedule_Doctor_Account_AccountIdAndStatus(
                5, 3, AppointmentStatus.dang_kham)).thenReturn(true);
        when(doctorRepository.findByAccount_AccountId(3)).thenReturn(Optional.of(new Doctor()));
        when(planRepository.findById(1)).thenReturn(Optional.of(plan));
        when(stepRepository.findById(3)).thenReturn(Optional.of(step));
        when(stepRepository.findByTreatmentPlan_PlanIdInOrderByStepOrder(List.of(1))).thenReturn(List.of(step));
        when(stepRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private static StepRequest stepRequest(String content, LocalDate date) {
        StepRequest request = new StepRequest();
        request.setContent(content);
        request.setPlannedDate(date);
        return request;
    }

    private static StepRequest stepUpdate(LocalDate date) {
        return stepRequest("mới", date);
    }

    // Lịch hẹn gắn với bước, đủ dữ liệu để dựng AffectedBookingDto
    private static Appointment linkedAppointment() {
        Account account = new Account();
        account.setPhone("0900000001");
        Patient patient = new Patient();
        patient.setPatientId(5);
        patient.setFullName("Trần Bình");
        patient.setAccount(account);
        Doctor doctor = new Doctor();
        doctor.setDoctorId(1);
        doctor.setFullName("Lê An");
        WorkSchedule schedule = new WorkSchedule();
        schedule.setDoctor(doctor);
        schedule.setWorkDate(TODAY.plusDays(2));
        Appointment appointment = new Appointment();
        appointment.setAppointmentId(40);
        appointment.setPatient(patient);
        appointment.setWorkSchedule(schedule);
        appointment.setAppointmentTime(LocalTime.of(9, 0));
        return appointment;
    }

    private static ResponseCode codeOf(Runnable action) {
        return assertThrows(AppException.class, action::run).getResponseCode();
    }

    @Test
    void createsPlanWithNumberedSteps() {
        PlanCreateRequest request = new PlanCreateRequest();
        request.setPatientId(5);
        request.setPlanName(" Niềng răng ");
        request.setSteps(List.of(stepRequest("a", null), stepRequest("b", TODAY)));

        var created = service.create(request, DOCTOR);

        assertEquals("Niềng răng", created.getPlanName());
        assertEquals(TODAY, created.getStartDate());
        assertEquals(List.of(1, 2), created.getSteps().stream().map(s -> s.getStepOrder()).toList());
    }

    @Test
    void onlyDoctorExaminingThePatientCanChangeIt() {
        UserPrincipal other = new UserPrincipal(4, "bs2", "bac_si", true);
        PlanCreateRequest request = new PlanCreateRequest();
        request.setPatientId(5);

        assertEquals(ResponseCode.PATIENT_NOT_FOUND, codeOf(() -> service.create(request, other)));
        assertEquals(ResponseCode.TREATMENT_PLAN_NOT_FOUND,
                codeOf(() -> service.addStep(1, stepRequest("a", null), other)));
        assertEquals(ResponseCode.STEP_NOT_FOUND, codeOf(() -> service.updateStep(3, stepUpdate(null), other)));
        // bác sĩ đang khám sửa được dù không phải người lập
        assertEquals(3, service.addStep(1, stepRequest("a", null), DOCTOR).getSteps().get(1).getStepOrder());
    }

    @Test
    void rejectsPastDate() {
        assertEquals(ResponseCode.BAD_REQUEST,
                codeOf(() -> service.addStep(1, stepRequest("a", TODAY.minusDays(1)), DOCTOR)));
        assertEquals(ResponseCode.BAD_REQUEST,
                codeOf(() -> service.updateStep(3, stepUpdate(TODAY.minusDays(1)), DOCTOR)));
    }

    @Test
    void keepsOldPastDateAndLocksDoneStepAndCompletedPlan() {
        step.setPlannedDate(TODAY.minusDays(5));
        service.updateStep(3, stepUpdate(TODAY.minusDays(5)), DOCTOR);
        assertEquals("mới", step.getContent());

        step.setStatus(StepStatus.da_thuc_hien);
        assertEquals(ResponseCode.STEP_NOT_AVAILABLE,
                codeOf(() -> service.updateStep(3, stepUpdate(null), DOCTOR)));
        plan.setStatus(PlanStatus.hoan_thanh);
        assertEquals(ResponseCode.PLAN_NOT_EDITABLE,
                codeOf(() -> service.updateStep(3, stepUpdate(null), DOCTOR)));
        verify(stepRepository, never()).save(any());
    }

    @Test
    void addingStepReopensCompletedPlan() {
        plan.setStatus(PlanStatus.hoan_thanh);

        service.addStep(1, stepRequest("a", null), DOCTOR);

        assertEquals(PlanStatus.dang_thuc_hien, plan.getStatus());
    }

    @Test
    void stoppingCancelsPendingStepsAndMarksPlanStoppedWhenNothingWasDone() {
        when(appointmentRepository.findLinkedToSteps(eq(List.of(3)), any(), eq(TODAY))).thenReturn(List.of(linkedAppointment()));

        var change = service.stopPlan(1, new com.dentalclinic.treatment.dto.PlanConfirmRequest());

        assertEquals(StepStatus.huy, step.getStatus());
        assertEquals(PlanStatus.tam_dung, plan.getStatus());
        assertEquals(1, change.getAffectedAppointments().size());
        assertEquals("lo_trinh", change.getAffectedAppointments().get(0).getCause());
        assertEquals("0900000001", change.getAffectedAppointments().get(0).getPhone());
    }

    @Test
    void stoppingKeepsPlanCompletedWhenStepsWereDone() {
        doAnswer(i -> {
            plan.setStatus(PlanStatus.hoan_thanh);
            return null;
        }).when(stepProgressService).refreshPlanStatus(plan);

        service.stopPlan(1, new com.dentalclinic.treatment.dto.PlanConfirmRequest());

        assertEquals(PlanStatus.hoan_thanh, plan.getStatus());
    }

    @Test
    void completedPlanCannotBeChangedByStatusApi() {
        plan.setStatus(PlanStatus.hoan_thanh);

        assertEquals(ResponseCode.PLAN_NOT_EDITABLE, codeOf(() -> service.stopPlan(1, new com.dentalclinic.treatment.dto.PlanConfirmRequest())));
        assertEquals(ResponseCode.PLAN_NOT_EDITABLE, codeOf(() -> service.changeStep(3, StepStatus.huy, new com.dentalclinic.treatment.dto.PlanConfirmRequest())));
    }

    @Test
    void restoringStepOfCompletedPlanReopensIt() {
        plan.setStatus(PlanStatus.hoan_thanh);
        step.setStatus(StepStatus.huy);
        doAnswer(i -> {
            plan.setStatus(PlanStatus.dang_thuc_hien);
            return null;
        }).when(stepProgressService).refreshPlanStatus(plan);

        service.changeStep(3, StepStatus.chua_thuc_hien, new com.dentalclinic.treatment.dto.PlanConfirmRequest());

        assertEquals(StepStatus.chua_thuc_hien, step.getStatus());
        assertEquals(PlanStatus.dang_thuc_hien, plan.getStatus());
    }

    @Test
    void cancellingStepListsItsAppointmentsAndRefreshesPlan() {
        when(appointmentRepository.findLinkedToSteps(eq(List.of(3)), any(), eq(TODAY))).thenReturn(List.of(linkedAppointment()));

        var change = service.changeStep(3, StepStatus.huy, new com.dentalclinic.treatment.dto.PlanConfirmRequest());

        assertEquals(StepStatus.huy, step.getStatus());
        assertEquals(1, change.getAffectedAppointments().size());
        verify(stepProgressService).refreshPlanStatus(plan);
    }

    @Test
    void restoringStepHasNoAffectedAppointmentsAndDoneStepIsLocked() {
        step.setStatus(StepStatus.huy);
        var change = service.changeStep(3, StepStatus.chua_thuc_hien, new com.dentalclinic.treatment.dto.PlanConfirmRequest());

        assertEquals(StepStatus.chua_thuc_hien, step.getStatus());
        assertTrue(change.getAffectedAppointments().isEmpty());

        step.setStatus(StepStatus.da_thuc_hien);
        assertEquals(ResponseCode.STEP_NOT_AVAILABLE, codeOf(() -> service.changeStep(3, StepStatus.huy, new com.dentalclinic.treatment.dto.PlanConfirmRequest())));
        assertEquals(ResponseCode.BAD_REQUEST, codeOf(() -> service.changeStep(3, StepStatus.da_thuc_hien, new com.dentalclinic.treatment.dto.PlanConfirmRequest())));
    }
}
