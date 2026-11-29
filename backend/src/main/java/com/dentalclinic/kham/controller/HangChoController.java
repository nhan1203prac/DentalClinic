package com.dentalclinic.kham.controller;

import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.kham.dto.DoiTrangThaiRequest;
import com.dentalclinic.kham.dto.HangChoDto;
import com.dentalclinic.kham.service.HangChoService;
import com.dentalclinic.security.UserPrincipal;

// Hàng chờ khám của bác sĩ
@RestController
@RequiredArgsConstructor
public class HangChoController {
    private final HangChoService hangChoService;

    @GetMapping("/bac-si/me/hang-cho")
    @PreAuthorize("hasRole('BAC_SI')")
    public ApiResponse<List<HangChoDto>> myQueue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(hangChoService.myQueue(ngay, user));
    }

    @PatchMapping("/lich-hen/{id}/trang-thai")
    @PreAuthorize("hasRole('BAC_SI')")
    public ApiResponse<HangChoDto> changeStatus(@PathVariable Integer id,
            @Valid @RequestBody DoiTrangThaiRequest request, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(hangChoService.changeStatus(id, request.getTrangThai(), user));
    }
}
