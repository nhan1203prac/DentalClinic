package com.dentalclinic.treatment.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.DetailStatus;
import com.dentalclinic.appointment.repository.AppointmentDetailRepository;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentStep;
import com.dentalclinic.treatment.repository.TreatmentStepRepository;

// Thực hiện bước qua dòng dịch vụ của lượt khám (BR-41, BR-42). Gọi bên trong transaction của màn khám.
@Service
@RequiredArgsConstructor
public class StepProgressService {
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
            }
        } else if (step.getStatus() == StepStatus.da_thuc_hien && !appointmentDetailRepository
                .existsByStep_StepIdAndStatusAndDetailIdNot(step.getStepId(), DetailStatus.da_thuc_hien,
                        detail.getDetailId())) {
            step.setStatus(StepStatus.chua_thuc_hien);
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
