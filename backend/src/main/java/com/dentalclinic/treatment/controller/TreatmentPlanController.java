package com.dentalclinic.treatment.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.treatment.dto.PlanCreateRequest;
import com.dentalclinic.treatment.dto.PlanDto;
import com.dentalclinic.treatment.dto.PlanUpdateRequest;
import com.dentalclinic.treatment.dto.StepRequest;
import com.dentalclinic.treatment.dto.StepUpdateRequest;
import com.dentalclinic.treatment.service.TreatmentPlanService;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('BAC_SI')")
public class TreatmentPlanController {
    private final TreatmentPlanService treatmentPlanService;

    @PostMapping("/lo-trinh")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PlanDto> create(@Valid @RequestBody PlanCreateRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(treatmentPlanService.create(request, user));
    }

    @PutMapping("/lo-trinh/{id}")
    public ApiResponse<PlanDto> update(@PathVariable Integer id, @Valid @RequestBody PlanUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(treatmentPlanService.update(id, request, user));
    }

    @PostMapping("/lo-trinh/{id}/buoc")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PlanDto> addStep(@PathVariable Integer id, @Valid @RequestBody StepRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(treatmentPlanService.addStep(id, request, user));
    }

    @PutMapping("/buoc/{id}")
    public ApiResponse<PlanDto> updateStep(@PathVariable Integer id, @Valid @RequestBody StepUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(treatmentPlanService.updateStep(id, request, user));
    }
}
