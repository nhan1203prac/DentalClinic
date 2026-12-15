package com.dentalclinic.treatment.service;

import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.appointment.entity.DetailStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.treatment.repository.TreatmentStepRepository;

// Thực hiện bước qua dòng dịch vụ của lượt khám (BR-41, BR-42). Gọi bên trong transaction của màn khám.
@Service
@RequiredArgsConstructor
public class StepProgressService {
    // Lịch còn giữ bước; đã hủy, vắng mặt hay đã khám xong mà bước chưa làm thì không tính
    private static final List<AppointmentStatus> HOLDING =
            List.of(AppointmentStatus.da_dat, AppointmentStatus.da_den, AppointmentStatus.dang_kham);

    private final TreatmentStepRepository stepRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;

    // BR-42: mọi chỗ gắn bước vào lịch hẹn đều lấy bước qua đây. Bước phải thuộc lộ trình của chính người
    // khám trong lịch; bước của người khác cũng báo "không tìm thấy" để không lộ lộ trình.
    public TreatmentStep findOwnStep(Integer stepId, Appointment appointment) {
        return stepRepository.findById(stepId)
                .filter(s -> s.getTreatmentPlan().getPatient().getPatientId()
                        .equals(appointment.getPatient().getPatientId()))
                .orElseThrow(() -> new AppException(ResponseCode.STEP_NOT_FOUND));
    }

    // Bước được phép gắn vào một dòng mới của lịch hẹn: đúng người, chưa có trong lịch, còn thực hiện được
    public TreatmentStep findForLinking(Integer stepId, Appointment appointment, List<AppointmentDetail> details) {
        TreatmentStep step = findOwnStep(stepId, appointment);
        if (details.stream().anyMatch(d -> d.getStep() != null && d.getStep().getStepId().equals(stepId))) {
            throw new AppException(ResponseCode.STEP_NOT_AVAILABLE, "Bước này đã có trong lượt khám");
        }
        checkPerformable(step);
        return step;
    }

    // Dịch vụ dự kiến của bước thuộc đúng người khám; null nếu không có bước hoặc bước chưa gắn dịch vụ
    public Integer plannedServiceId(Integer stepId, Appointment appointment) {
        if (stepId == null) {
            return null;
        }
        DentalService service = findOwnStep(stepId, appointment).getDentalService();
        return service == null ? null : service.getServiceId();
    }

    // BR-44: bước kế tiếp là bước đang chờ có thứ tự nhỏ nhất của lộ trình; bệnh nhân chỉ đặt được bước này
    public boolean isNextPending(TreatmentStep step) {
        return stepRepository
                .findByTreatmentPlan_PlanIdInOrderByStepOrder(List.of(step.getTreatmentPlan().getPlanId())).stream()
                .filter(s -> s.getStatus() == StepStatus.chua_thuc_hien)
                .findFirst()
                .map(s -> s.getStepId().equals(step.getStepId()))
                .orElse(false);
    }

    // BR-43, BR-44: bước đã có lịch còn hiệu lực từ hôm nay trở đi
    public boolean hasActiveAppointment(Integer stepId, LocalDate today) {
        return appointmentDetailRepository
                .existsByStep_StepIdAndAppointment_StatusInAndAppointment_WorkSchedule_WorkDateGreaterThanEqual(
                        stepId, HOLDING, today);
    }

    // BR-45: không còn bước chờ làm và đã làm ít nhất một bước thì lộ trình hoàn thành; có bước chờ trở lại thì mở lại.
    // Hủy hết mà chưa làm bước nào thì coi như đã dừng: tạm dừng và không còn bước chờ
    public void refreshPlanStatus(TreatmentPlan plan) {
        List<TreatmentStep> steps = stepRepository.findByTreatmentPlan_PlanIdInOrderByStepOrder(List.of(plan.getPlanId()));
        boolean pending = steps.stream().anyMatch(s -> s.getStatus() == StepStatus.chua_thuc_hien);
        boolean done = steps.stream().anyMatch(s -> s.getStatus() == StepStatus.da_thuc_hien);
        if (plan.getStatus() == PlanStatus.hoan_thanh || plan.getStatus() == PlanStatus.tam_dung) {
            // lộ trình đã hoàn thành hoặc đã dừng mở lại khi có bước chờ trở lại (khôi phục hoặc thêm bước)
            if (pending) {
                plan.setStatus(PlanStatus.dang_thuc_hien);
            } else if (done && plan.getStatus() == PlanStatus.tam_dung) {
                plan.setStatus(PlanStatus.hoan_thanh);
            }
        } else if (!pending && done) {
            plan.setStatus(PlanStatus.hoan_thanh);
        } else if (!pending && plan.getStatus() == PlanStatus.dang_thuc_hien) {
            plan.setStatus(PlanStatus.tam_dung);
        }
    }

    // BR-41: dòng đã thực hiện thì bước đã thực hiện; đổi lại khi còn đang khám thì bước trở về chưa thực hiện
    public void sync(AppointmentDetail detail) {
        TreatmentStep step = detail.getStep();
        if (step == null) {
            return;
        }
        if (detail.getStatus() == DetailStatus.da_thuc_hien) {
            if (step.getStatus() != StepStatus.da_thuc_hien) {
                checkPerformable(step);
                step.setStatus(StepStatus.da_thuc_hien);
                refreshPlanStatus(step.getTreatmentPlan());
            }
        } else if (step.getStatus() == StepStatus.da_thuc_hien && !appointmentDetailRepository
                .existsByStep_StepIdAndStatusAndDetailIdNot(step.getStepId(), DetailStatus.da_thuc_hien,
                        detail.getDetailId())) {
            step.setStatus(StepStatus.chua_thuc_hien);
            refreshPlanStatus(step.getTreatmentPlan());
        }
    }

    private static void checkPerformable(TreatmentStep step) {
        if (step.getTreatmentPlan().getStatus() != PlanStatus.dang_thuc_hien) {
            throw new AppException(ResponseCode.STEP_NOT_AVAILABLE, "Lộ trình không ở trạng thái đang thực hiện");
        }
        if (step.getStatus() != StepStatus.chua_thuc_hien) {
            throw new AppException(ResponseCode.STEP_NOT_AVAILABLE, "Bước đã thực hiện hoặc đã hủy");
        }
    }
}
