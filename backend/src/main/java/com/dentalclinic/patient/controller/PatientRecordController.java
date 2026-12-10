package com.dentalclinic.patient.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.patient.dto.PatientRecordDto;
import com.dentalclinic.patient.service.PatientRecordService;
import com.dentalclinic.security.UserPrincipal;

@RestController
@RequiredArgsConstructor
public class PatientRecordController {
    private final PatientRecordService patientRecordService;

    @GetMapping("/benh-nhan/{id}/ho-so")
    @PreAuthorize("hasAnyRole('BENH_NHAN', 'NHAN_VIEN', 'BAC_SI', 'CHU_PHONG_KHAM')")
    public ApiResponse<PatientRecordDto> get(@PathVariable Integer id, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(patientRecordService.get(id, user));
    }
}
