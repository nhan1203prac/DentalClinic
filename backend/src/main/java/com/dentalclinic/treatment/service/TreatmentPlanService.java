package com.dentalclinic.treatment.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.repository.DoctorRepository;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.service.StaffCancellationService;
import com.dentalclinic.appointment.repository.AppointmentRepository;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.catalog.entity.ServiceStatus;
import com.dentalclinic.catalog.repository.DentalServiceRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.patient.repository.PatientRepository;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.appointment.dto.AffectedBookingDto;
import com.dentalclinic.treatment.dto.PlanChangeDto;
import com.dentalclinic.treatment.dto.PlanConfirmRequest;
import com.dentalclinic.treatment.dto.PlanCreateRequest;
import com.dentalclinic.treatment.dto.PlanDto;
import com.dentalclinic.treatment.dto.PlanUpdateRequest;
import com.dentalclinic.treatment.dto.StepRequest;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.treatment.repository.TreatmentPlanRepository;
import com.dentalclinic.treatment.repository.TreatmentStepRepository;

// Lộ trình điều trị (BR-40). Bác sĩ nào đang khám người đó thì được lập và sửa lộ trình của người đó,
// vì khi tái khám người bệnh có thể đổi bác sĩ.
@Service
@RequiredArgsConstructor
public class TreatmentPlanService {
    // Lịch chưa khám: đã đặt hoặc đã đến
    private static final List<AppointmentStatus> AFFECTED_STATUSES =
            List.of(AppointmentStatus.da_dat, AppointmentStatus.da_den);

    private final TreatmentPlanRepository planRepository;
    private final TreatmentStepRepository stepRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DentalServiceRepository dentalServiceRepository;
    private final StepProgressService stepProgressService;
    private final Clock clock;
    private final StaffCancellationService staffCancellationService;

    @Transactional(readOnly = true)
    public List<PlanDto> plansOf(Integer patientId) {
        List<TreatmentPlan> plans = planRepository.findByPatient_PatientIdOrderByPlanId(patientId);
        if (plans.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<TreatmentStep>> steps = stepRepository
                .findByTreatmentPlan_PlanIdInOrderByStepOrder(plans.stream().map(TreatmentPlan::getPlanId).toList())
                .stream()
                .collect(Collectors.groupingBy(s -> s.getTreatmentPlan().getPlanId()));
        return plans.stream().map(p -> PlanDto.of(p, steps.getOrDefault(p.getPlanId(), List.of()))).toList();
    }

    @Transactional
    public PlanDto create(PlanCreateRequest request, UserPrincipal user) {
        if (!isExamining(request.getPatientId(), user)) {
            throw new AppException(ResponseCode.PATIENT_NOT_FOUND);
        }
        Doctor doctor = doctorRepository.findByAccount_AccountId(user.getAccountId())
                .orElseThrow(() -> new AppException(ResponseCode.DOCTOR_NOT_FOUND));
        TreatmentPlan plan = new TreatmentPlan();
        plan.setPatient(patientRepository.getReferenceById(request.getPatientId()));
        plan.setDoctor(doctor);
        plan.setPlanName(request.getPlanName().trim());
        plan.setStartDate(LocalDate.now(clock));
        planRepository.save(plan);

        List<TreatmentStep> steps = new ArrayList<>();
        for (StepRequest stepRequest : request.getSteps()) {
            steps.add(newStep(plan, steps.size() + 1, stepRequest));
        }
        return PlanDto.of(plan, steps);
    }

    @Transactional
    public PlanDto update(Integer planId, PlanUpdateRequest request, UserPrincipal user) {
        TreatmentPlan plan = findPlan(planId, user);
        checkEditable(plan);
        plan.setPlanName(request.getPlanName().trim());
        return PlanDto.of(plan, stepsOf(planId));
    }

    // Số thứ tự tự tăng, không đổi chỗ và không xóa bước. Thêm bước vào lộ trình đã hoàn thành thì mở lại (BR-45)
    @Transactional
    public PlanDto addStep(Integer planId, StepRequest request, UserPrincipal user) {
        TreatmentPlan plan = findPlan(planId, user);
        if (plan.getStatus() == PlanStatus.hoan_thanh) {
            plan.setStatus(PlanStatus.dang_thuc_hien);
        }
        List<TreatmentStep> steps = new ArrayList<>(stepsOf(planId));
        int order = steps.stream().mapToInt(TreatmentStep::getStepOrder).max().orElse(0) + 1;
        steps.add(newStep(plan, order, request));
        return PlanDto.of(plan, steps);
    }

    @Transactional
    public PlanDto updateStep(Integer stepId, StepRequest request, UserPrincipal user) {
        TreatmentStep step = stepRepository.findById(stepId)
                .filter(s -> isExamining(s.getTreatmentPlan().getPatient().getPatientId(), user))
                .orElseThrow(() -> new AppException(ResponseCode.STEP_NOT_FOUND));
        TreatmentPlan plan = step.getTreatmentPlan();
        checkEditable(plan);
        if (step.getStatus() == StepStatus.da_thuc_hien) {
            throw new AppException(ResponseCode.STEP_NOT_AVAILABLE, "Bước đã thực hiện, không sửa được");
        }
        // ngày cũ đã qua vẫn giữ được, chỉ ngày mới nhập mới phải từ hôm nay
        if (!Objects.equals(step.getPlannedDate(), request.getPlannedDate())) {
            checkDate(request.getPlannedDate());
        }
        apply(step, request);
        return PlanDto.of(plan, stepsOf(plan.getPlanId()));
    }

    // Dừng lộ trình do nhân viên hay bác sĩ (kể cả khi không đang khám người đó, vì bệnh nhân có thể gọi điện báo
    // không điều trị nữa): hủy mọi bước còn chờ. Đã làm ít nhất một bước thì lộ trình hoàn thành (BR-45), chưa làm
    // bước nào thì chuyển tam_dung và không còn bước chờ, tức "đã dừng". Lịch hẹn chưa khám gắn với các bước vừa hủy
    // được trả về; cancelAffected thì hủy luôn và thông báo, dryRun thì chỉ xem trước.
    @Transactional
    public PlanChangeDto stopPlan(Integer planId, PlanConfirmRequest options) {
        TreatmentPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new AppException(ResponseCode.TREATMENT_PLAN_NOT_FOUND));
        checkEditable(plan);
        List<TreatmentStep> steps = stepsOf(planId);
        List<TreatmentStep> pending = steps.stream().filter(st -> st.getStatus() == StepStatus.chua_thuc_hien).toList();
        List<Integer> pendingIds = pending.stream().map(TreatmentStep::getStepId).toList();
        if (options.isDryRun()) {
            return new PlanChangeDto(PlanDto.of(plan, steps), toDtos(linkedAppointments(pendingIds)));
        }
        pending.forEach(st -> st.setStatus(StepStatus.huy));
        stepProgressService.refreshPlanStatus(plan);
        if (plan.getStatus() != PlanStatus.hoan_thanh) {
            plan.setStatus(PlanStatus.tam_dung);
        }
        return new PlanChangeDto(PlanDto.of(plan, steps), settle(pendingIds, options));
    }

    // Hủy hoặc khôi phục một bước. Bước đã thực hiện không đổi được; hủy bước cuối đang chờ có thể làm xong lộ trình
    @Transactional
    public PlanChangeDto changeStep(Integer stepId, StepStatus status, PlanConfirmRequest options) {
        if (status != StepStatus.huy && status != StepStatus.chua_thuc_hien) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Chỉ chuyển được sang hủy hoặc chưa thực hiện");
        }
        TreatmentStep step = stepRepository.findById(stepId)
                .orElseThrow(() -> new AppException(ResponseCode.STEP_NOT_FOUND));
        TreatmentPlan plan = step.getTreatmentPlan();
        // khôi phục bước của lộ trình đã hoàn thành (kể cả vì đã dừng) thì mở lại lộ trình ở refreshPlanStatus
        if (status == StepStatus.huy) {
            checkEditable(plan);
        }
        if (step.getStatus() == StepStatus.da_thuc_hien) {
            throw new AppException(ResponseCode.STEP_NOT_AVAILABLE, "Bước đã thực hiện, không đổi được");
        }
        boolean cancelling = status == StepStatus.huy;
        if (options.isDryRun()) {
            return new PlanChangeDto(PlanDto.of(plan, stepsOf(plan.getPlanId())),
                    cancelling ? toDtos(linkedAppointments(List.of(stepId))) : List.of());
        }
        step.setStatus(status);
        stepProgressService.refreshPlanStatus(plan);
        return new PlanChangeDto(PlanDto.of(plan, stepsOf(plan.getPlanId())),
                cancelling ? settle(List.of(stepId), options) : List.of());
    }

    // Lịch chưa khám gắn với các bước; đã xác nhận thì hủy luôn
    private List<AffectedBookingDto> settle(List<Integer> stepIds, PlanConfirmRequest options) {
        List<Appointment> linked = linkedAppointments(stepIds);
        List<AffectedBookingDto> result = toDtos(linked);
        if (options.isCancelAffected()) {
            staffCancellationService.cancelForPlanChange(linked, options.getMessage());
        }
        return result;
    }

    private List<Appointment> linkedAppointments(List<Integer> stepIds) {
        return stepIds.isEmpty() ? List.of()
                : appointmentRepository.findLinkedToSteps(stepIds, AFFECTED_STATUSES, LocalDate.now(clock));
    }

    private static List<AffectedBookingDto> toDtos(List<Appointment> appointments) {
        return appointments.stream().map(a -> AffectedBookingDto.of(a, "lo_trinh")).toList();
    }

    private TreatmentStep newStep(TreatmentPlan plan, int order, StepRequest request) {
        checkDate(request.getPlannedDate());
        TreatmentStep step = new TreatmentStep();
        step.setTreatmentPlan(plan);
        step.setStepOrder(order);
        apply(step, request);
        return stepRepository.save(step);
    }

    private void apply(TreatmentStep step, StepRequest request) {
        step.setDentalService(serviceFor(step, request.getServiceId()));
        step.setContent(request.getContent().trim());
        step.setPlannedDate(request.getPlannedDate());
    }

    // Dịch vụ đã gắn từ trước được giữ dù nay ngừng áp dụng; chọn mới thì phải còn áp dụng
    private DentalService serviceFor(TreatmentStep step, Integer serviceId) {
        if (serviceId == null) {
            return null;
        }
        DentalService current = step.getDentalService();
        if (current != null && current.getServiceId().equals(serviceId)) {
            return current;
        }
        return dentalServiceRepository.findById(serviceId)
                .filter(s -> s.getStatus() == ServiceStatus.kich_hoat)
                .orElseThrow(() -> new AppException(ResponseCode.SERVICE_NOT_FOUND));
    }

    private void checkDate(LocalDate date) {
        if (date != null && date.isBefore(LocalDate.now(clock))) {
            throw new AppException(ResponseCode.BAD_REQUEST, "Ngày dự kiến không được ở quá khứ");
        }
    }

    private TreatmentPlan findPlan(Integer planId, UserPrincipal user) {
        return planRepository.findById(planId)
                .filter(p -> isExamining(p.getPatient().getPatientId(), user))
                .orElseThrow(() -> new AppException(ResponseCode.TREATMENT_PLAN_NOT_FOUND));
    }

    private static void checkEditable(TreatmentPlan plan) {
        if (plan.getStatus() == PlanStatus.hoan_thanh) {
            throw new AppException(ResponseCode.PLAN_NOT_EDITABLE);
        }
    }

    private boolean isExamining(Integer patientId, UserPrincipal user) {
        return appointmentRepository.existsByPatient_PatientIdAndWorkSchedule_Doctor_Account_AccountIdAndStatus(
                patientId, user.getAccountId(), AppointmentStatus.dang_kham);
    }

    private List<TreatmentStep> stepsOf(Integer planId) {
        return stepRepository.findByTreatmentPlan_PlanIdInOrderByStepOrder(List.of(planId));
    }
}
