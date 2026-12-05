package com.dentalclinic.examination.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.appointment.dto.MedicalHistoryRequest;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.examination.dto.AppointmentDetailsRequest;
import com.dentalclinic.examination.dto.ExamDto;
import com.dentalclinic.examination.dto.ExamUpdateRequest;
import com.dentalclinic.examination.dto.ToothChartRequest;
import com.dentalclinic.examination.service.ExamService;
import com.dentalclinic.security.UserPrincipal;

// Màn khám của bác sĩ
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('BAC_SI')")
public class ExamController {
    private final ExamService examService;

    @GetMapping("/ho-so-kham/{id}")
    public ApiResponse<ExamDto> get(@PathVariable Integer id, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(examService.get(id, user));
    }

    @PutMapping("/ho-so-kham/{id}")
    public ApiResponse<ExamDto> update(@PathVariable Integer id, @Valid @RequestBody ExamUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(examService.update(id, request, user));
    }

    @PutMapping("/ho-so-kham/{id}/so-do-rang")
    public ApiResponse<ExamDto> saveTeeth(@PathVariable Integer id, @Valid @RequestBody ToothChartRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(examService.saveTeeth(id, request, user));
    }

    @PutMapping("/lich-hen/{id}/chi-tiet")
    public ApiResponse<ExamDto> saveDetails(@PathVariable Integer id,
            @Valid @RequestBody AppointmentDetailsRequest request, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(examService.saveDetails(id, request, user));
    }

    @PostMapping("/benh-nhan/{id}/tien-su")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ExamDto.History> addHistory(@PathVariable Integer id,
            @Valid @RequestBody MedicalHistoryRequest request, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(examService.addHistory(id, request, user));
    }
}
