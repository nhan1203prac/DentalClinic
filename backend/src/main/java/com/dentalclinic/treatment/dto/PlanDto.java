package com.dentalclinic.treatment.dto;

import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import com.dentalclinic.treatment.entity.TreatmentPlan;
import com.dentalclinic.treatment.entity.TreatmentStep;

@Getter
@AllArgsConstructor
public class PlanDto {
    private final Integer planId;
    private final String planName;
    private final LocalDate startDate;
    private final String status;
    // Bác sĩ lập lộ trình (mặc định khi đặt tái khám, BR-44)
    private final Integer doctorId;
    private final String doctorName;
    private final List<Step> steps;

    @Getter
    @AllArgsConstructor
    public static class Step {
        private final Integer stepId;
        private final Integer stepOrder;
        private final Integer serviceId;
        private final String serviceName;
        private final String content;
        private final LocalDate plannedDate;
        private final String status;

        public static Step of(TreatmentStep s) {
            var service = s.getDentalService();
            return new Step(s.getStepId(), s.getStepOrder(), service == null ? null : service.getServiceId(),
                    service == null ? null : service.getServiceName(), s.getContent(), s.getPlannedDate(),
                    s.getStatus().name());
        }
    }

    public static PlanDto of(TreatmentPlan plan, List<TreatmentStep> steps) {
        return new PlanDto(plan.getPlanId(), plan.getPlanName(), plan.getStartDate(), plan.getStatus().name(),
                plan.getDoctor().getDoctorId(), plan.getDoctor().getFullName(), steps.stream().map(Step::of).toList());
    }
}
