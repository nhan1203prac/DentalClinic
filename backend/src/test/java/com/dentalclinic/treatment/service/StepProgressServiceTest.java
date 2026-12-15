package com.dentalclinic.treatment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.DetailStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.treatment.repository.TreatmentStepRepository;

// BR-41, BR-42
class StepProgressServiceTest {
    private AppointmentDetailRepository detailRepository;
    private TreatmentStepRepository stepRepository;
    private StepProgressService service;
    private Appointment appointment;
    private TreatmentPlan plan;
    private TreatmentStep step;
    private AppointmentDetail detail;

    @BeforeEach
    void setUp() {
        stepRepository = mock(TreatmentStepRepository.class);
        detailRepository = mock(AppointmentDetailRepository.class);
        service = new StepProgressService(stepRepository, detailRepository);
        plan = new TreatmentPlan();
        plan.setPlanId(1);
        plan.setPatient(patient(5));
        step = new TreatmentStep();
        step.setStepId(3);
        step.setTreatmentPlan(plan);
        appointment = new Appointment();
        appointment.setPatient(patient(5));
        detail = new AppointmentDetail();
        detail.setDetailId(20);
        detail.setStep(step);
        when(stepRepository.findById(3)).thenReturn(Optional.of(step));
    }

    private static Patient patient(int id) {
        Patient patient = new Patient();
        patient.setPatientId(id);
        return patient;
    }

    private static ResponseCode codeOf(Runnable action) {
        return assertThrows(AppException.class, action::run).getResponseCode();
    }

    @Test
    void linksOnlyPerformableStepOfThisPatient() {
        assertEquals(step, service.findForLinking(3, appointment, List.of()));
        assertEquals(ResponseCode.STEP_NOT_AVAILABLE,
                codeOf(() -> service.findForLinking(3, appointment, List.of(detail))));
        plan.setStatus(PlanStatus.tam_dung);
        assertEquals(ResponseCode.STEP_NOT_AVAILABLE, codeOf(() -> service.findForLinking(3, appointment, List.of())));
        plan.setStatus(PlanStatus.dang_thuc_hien);
        step.setStatus(StepStatus.huy);
        assertEquals(ResponseCode.STEP_NOT_AVAILABLE, codeOf(() -> service.findForLinking(3, appointment, List.of())));
        appointment.setPatient(patient(6));
        assertEquals(ResponseCode.STEP_NOT_FOUND, codeOf(() -> service.findForLinking(3, appointment, List.of())));
    }

    @Test
    void onlyTheFirstPendingStepIsNext() {
        TreatmentStep later = new TreatmentStep();
        later.setStepId(4);
        later.setTreatmentPlan(plan);
        when(stepRepository.findByTreatmentPlan_PlanIdInOrderByStepOrder(List.of(1))).thenReturn(List.of(step, later));

        assertEquals(true, service.isNextPending(step));
        assertEquals(false, service.isNextPending(later));
        // bước trước đã làm hoặc đã hủy thì tới lượt bước sau
        step.setStatus(StepStatus.huy);
        assertEquals(true, service.isNextPending(later));
    }

    @Test
    void hidesStepOfAnotherPatientEverywhere() {
        appointment.setPatient(patient(6));

        // không chọn dịch vụ vẫn phải báo không tìm thấy bước, không báo thiếu dịch vụ
        assertEquals(ResponseCode.STEP_NOT_FOUND, codeOf(() -> service.plannedServiceId(3, appointment)));
        assertEquals(ResponseCode.STEP_NOT_FOUND, codeOf(() -> service.findOwnStep(3, appointment)));
        assertEquals(ResponseCode.STEP_NOT_FOUND, codeOf(() -> service.findOwnStep(404, appointment)));
    }

    @Test
    void stepFollowsDetailStatus() {
        detail.setStatus(DetailStatus.da_thuc_hien);
        service.sync(detail);
        assertEquals(StepStatus.da_thuc_hien, step.getStatus());

        detail.setStatus(DetailStatus.khong_thuc_hien);
        service.sync(detail);
        assertEquals(StepStatus.chua_thuc_hien, step.getStatus());
    }

    @Test
    void keepsStepDoneByAnotherDetail() {
        step.setStatus(StepStatus.da_thuc_hien);
        detail.setStatus(DetailStatus.khong_thuc_hien);
        when(detailRepository.existsByStep_StepIdAndStatusAndDetailIdNot(3, DetailStatus.da_thuc_hien, 20))
                .thenReturn(true);

        service.sync(detail);

        assertEquals(StepStatus.da_thuc_hien, step.getStatus());
    }

    @Test
    void completesPlanWhenLastPendingStepIsDone() {
        plan.setPlanId(1);
        TreatmentStep other = new TreatmentStep();
        other.setStatus(StepStatus.huy);
        when(stepRepository.findByTreatmentPlan_PlanIdInOrderByStepOrder(List.of(1))).thenReturn(List.of(step, other));
        detail.setStatus(DetailStatus.da_thuc_hien);

        service.sync(detail);

        assertEquals(PlanStatus.hoan_thanh, plan.getStatus());
        // đổi lại thành không làm thì lộ trình mở lại
        detail.setStatus(DetailStatus.khong_thuc_hien);
        service.sync(detail);
        assertEquals(PlanStatus.dang_thuc_hien, plan.getStatus());
    }

    @Test
    void restoringStepReopensStoppedPlan() {
        plan.setStatus(PlanStatus.tam_dung);
        step.setStatus(StepStatus.chua_thuc_hien);
        when(stepRepository.findByTreatmentPlan_PlanIdInOrderByStepOrder(List.of(1))).thenReturn(List.of(step));

        service.refreshPlanStatus(plan);

        assertEquals(PlanStatus.dang_thuc_hien, plan.getStatus());
    }

    @Test
    void keepsPlanOpenWhileAnotherStepIsPending() {
        plan.setPlanId(1);
        TreatmentStep other = new TreatmentStep();
        when(stepRepository.findByTreatmentPlan_PlanIdInOrderByStepOrder(List.of(1))).thenReturn(List.of(step, other));
        detail.setStatus(DetailStatus.da_thuc_hien);

        service.sync(detail);

        assertEquals(PlanStatus.dang_thuc_hien, plan.getStatus());
    }

    @Test
    void planWithOnlyCancelledStepsIsStoppedNotCompleted() {
        plan.setPlanId(1);
        step.setStatus(StepStatus.huy);
        when(stepRepository.findByTreatmentPlan_PlanIdInOrderByStepOrder(List.of(1))).thenReturn(List.of(step));

        service.refreshPlanStatus(plan);

        assertEquals(PlanStatus.tam_dung, plan.getStatus());
    }

    @Test
    void refusesToPerformCancelledStep() {
        step.setStatus(StepStatus.huy);
        detail.setStatus(DetailStatus.da_thuc_hien);

        assertEquals(ResponseCode.STEP_NOT_AVAILABLE, codeOf(() -> service.sync(detail)));
    }
}
