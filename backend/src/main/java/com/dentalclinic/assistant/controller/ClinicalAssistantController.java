package com.dentalclinic.assistant.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.assistant.dto.AnalysisRequest;
import com.dentalclinic.assistant.dto.AnswerDto;
import com.dentalclinic.assistant.dto.SummaryRequest;
import com.dentalclinic.assistant.service.ClinicalAssistantService;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.security.UserPrincipal;

// BR-60: tóm tắt hồ sơ và phân tích triệu chứng chỉ dành cho bác sĩ, cho lượt đang khám của chính bác sĩ đó
@RestController
@RequestMapping("/tro-ly")
@RequiredArgsConstructor
@PreAuthorize("hasRole('BAC_SI')")
public class ClinicalAssistantController {
    private final ClinicalAssistantService clinicalAssistantService;

    @PostMapping("/tom-tat")
    public ApiResponse<AnswerDto> summarize(@Valid @RequestBody SummaryRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(clinicalAssistantService.summarize(request.getAppointmentId(), user));
    }

    @PostMapping("/phan-tich")
    public ApiResponse<AnswerDto> analyze(@Valid @RequestBody AnalysisRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(clinicalAssistantService.analyze(request.getAppointmentId(), request.getSymptoms(), user));
    }
}
