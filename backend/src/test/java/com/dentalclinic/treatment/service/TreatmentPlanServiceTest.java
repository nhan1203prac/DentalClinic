package com.dentalclinic.treatment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.dentalclinic.account.entity.Doctor;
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
import com.dentalclinic.treatment.dto.StepUpdateRequest;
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
    private TreatmentPlanService service;
    private TreatmentPlan plan;
    private TreatmentStep step;

    @BeforeEach
    void setUp() {
        TreatmentPlanRepository planRepository = mock(TreatmentPlanRepository.class);
        stepRepository = mock(TreatmentStepRepository.class);
        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        DoctorRepository doctorRepository = mock(DoctorRepository.class);
        stepProgressService = mock(StepProgressService.class);
        service = new TreatmentPlanService(planRepository, stepRepository, appointmentRepository,
                mock(PatientRepository.class), doctorRepository, mock(DentalServiceRepository.class),
                stepProgressService,
                Clock.fixed(TODAY.atTime(9, 0).atZone(ZONE).toInstant(), ZONE));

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

    private static StepUpdateRequest stepUpdate(StepStatus status, LocalDate date) {
        StepUpdateRequest request = new StepUpdateRequest();
        request.setContent("mới");
        request.setPlannedDate(date);
        request.setStatus(status);
        return request;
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
        assertEquals(ResponseCode.STEP_NOT_FOUND, codeOf(() -> service.updateStep(3, stepUpdate(null, null), other)));
        // bác sĩ đang khám sửa được dù không phải người lập
        assertEquals(3, service.addStep(1, stepRequest("a", null), DOCTOR).getSteps().get(1).getStepOrder());
    }

    @Test
    void rejectsPastDateAndManualCompletion() {
        assertEquals(ResponseCode.BAD_REQUEST,
                codeOf(() -> service.addStep(1, stepRequest("a", TODAY.minusDays(1)), DOCTOR)));
        assertEquals(ResponseCode.BAD_REQUEST,
                codeOf(() -> service.updateStep(3, stepUpdate(StepStatus.da_thuc_hien, null), DOCTOR)));
        PlanUpdateRequest update = new PlanUpdateRequest();
        update.setPlanName("x");
        update.setStatus(PlanStatus.hoan_thanh);
        assertEquals(ResponseCode.BAD_REQUEST, codeOf(() -> service.update(1, update, DOCTOR)));
    }

    @Test
    void keepsOldPastDateAndLocksDoneStepAndCompletedPlan() {
        step.setPlannedDate(TODAY.minusDays(5));
        service.updateStep(3, stepUpdate(StepStatus.huy, TODAY.minusDays(5)), DOCTOR);
        assertEquals(StepStatus.huy, step.getStatus());

        step.setStatus(StepStatus.da_thuc_hien);
        assertEquals(ResponseCode.STEP_NOT_AVAILABLE,
                codeOf(() -> service.updateStep(3, stepUpdate(null, null), DOCTOR)));
        plan.setStatus(PlanStatus.hoan_thanh);
        assertEquals(ResponseCode.PLAN_NOT_EDITABLE,
                codeOf(() -> service.updateStep(3, stepUpdate(null, null), DOCTOR)));
        verify(stepRepository, never()).save(any());
    }

    @Test
    void addingStepReopensCompletedPlan() {
        plan.setStatus(PlanStatus.hoan_thanh);

        service.addStep(1, stepRequest("a", null), DOCTOR);

        assertEquals(PlanStatus.dang_thuc_hien, plan.getStatus());
    }

    @Test
    void cancellingStepRefreshesPlanStatus() {
        service.updateStep(3, stepUpdate(StepStatus.huy, null), DOCTOR);

        verify(stepProgressService).refreshPlanStatus(plan);
    }
}
