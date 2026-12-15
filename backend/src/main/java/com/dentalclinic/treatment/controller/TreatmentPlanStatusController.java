package com.dentalclinic.treatment.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.treatment.dto.PlanChangeDto;
import com.dentalclinic.treatment.dto.PlanConfirmRequest;
import com.dentalclinic.treatment.dto.StepStatusRequest;
import com.dentalclinic.treatment.service.TreatmentPlanService;

// Nhân viên và bác sĩ dừng lộ trình, hủy hoặc khôi phục bước khi bệnh nhân báo; không cần đang khám người đó
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('NHAN_VIEN', 'BAC_SI')")
public class TreatmentPlanStatusController {
    private final TreatmentPlanService treatmentPlanService;

    @PostMapping("/lo-trinh/{id}/dung")
    public ApiResponse<PlanChangeDto> stopPlan(@PathVariable Integer id,
            @Valid @RequestBody(required = false) PlanConfirmRequest request) {
        return ApiResponse.success(treatmentPlanService.stopPlan(id, request != null ? request : new PlanConfirmRequest()));
    }

    @PatchMapping("/buoc/{id}/trang-thai")
    public ApiResponse<PlanChangeDto> changeStep(@PathVariable Integer id, @Valid @RequestBody StepStatusRequest request) {
        return ApiResponse.success(treatmentPlanService.changeStep(id, request.getStatus(), request));
    }
}
