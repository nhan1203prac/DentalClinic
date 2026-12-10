package com.dentalclinic.patient.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.common.PageResult;
import com.dentalclinic.patient.dto.PatientSummaryDto;
import com.dentalclinic.patient.service.PatientSearchService;

@RestController
@RequiredArgsConstructor
public class PatientSearchController {
    private final PatientSearchService patientSearchService;

    @GetMapping("/benh-nhan")
    @PreAuthorize("hasAnyRole('NHAN_VIEN', 'BAC_SI', 'CHU_PHONG_KHAM')")
    public ApiResponse<PageResult<PatientSummaryDto>> search(
            @RequestParam(name = "tuKhoa") String keyword,
            @RequestParam(name = "trang", defaultValue = "1") int page,
            @RequestParam(name = "kichThuoc", defaultValue = "10") int size) {
        return ApiResponse.success(patientSearchService.search(keyword, page, size));
    }
}
