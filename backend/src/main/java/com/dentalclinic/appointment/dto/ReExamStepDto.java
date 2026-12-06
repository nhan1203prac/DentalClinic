package com.dentalclinic.appointment.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import com.dentalclinic.treatment.entity.TreatmentStep;

// Bước điều trị đang chờ bệnh nhân đặt lịch tái khám
@Getter
@AllArgsConstructor
public class ReExamStepDto {
    private final Integer stepId;
    private final Integer stepOrder;
    private final String content;
    private final LocalDate plannedDate;
    private final Integer serviceId;
    private final String serviceName;
    private final Integer planId;
    private final String planName;
    // Bác sĩ lập lộ trình, được gợi ý mặc định (BR-44); bệnh nhân đổi được
    private final Integer doctorId;
    private final String doctorName;
    private final Integer patientId;
    private final String patientName;

    public static ReExamStepDto of(TreatmentStep s) {
        var plan = s.getTreatmentPlan();
        var service = s.getDentalService();
        return new ReExamStepDto(s.getStepId(), s.getStepOrder(), s.getContent(), s.getPlannedDate(),
                service == null ? null : service.getServiceId(), service == null ? null : service.getServiceName(),
                plan.getPlanId(), plan.getPlanName(), plan.getDoctor().getDoctorId(), plan.getDoctor().getFullName(),
                plan.getPatient().getPatientId(), plan.getPatient().getFullName());
    }
}
