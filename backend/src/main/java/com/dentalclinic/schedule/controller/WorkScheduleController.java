package com.dentalclinic.schedule.controller;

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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.schedule.dto.ScheduleChangeDto;
import com.dentalclinic.schedule.dto.WorkScheduleUpdateRequest;
import com.dentalclinic.schedule.dto.WorkScheduleDto;
import com.dentalclinic.schedule.dto.WeekScheduleRequest;
import com.dentalclinic.schedule.dto.WeekCopyDto;
import com.dentalclinic.schedule.dto.WeekCopyRequest;
import com.dentalclinic.schedule.service.WorkScheduleService;
import com.dentalclinic.security.UserPrincipal;

@RestController
@RequestMapping("/lich-lam-viec")
@RequiredArgsConstructor
public class WorkScheduleController {
    private final WorkScheduleService workScheduleService;

    @GetMapping
    @PreAuthorize("hasAnyRole('NHAN_VIEN', 'BAC_SI', 'CHU_PHONG_KHAM')")
    public ApiResponse<List<WorkScheduleDto>> list(
            @RequestParam(name = "tuNgay") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "denNgay") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(name = "maBacSi", required = false) Integer doctorId,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(workScheduleService.list(fromDate, toDate, doctorId, user));
    }

    @PostMapping("/sao-chep-tuan")
    @PreAuthorize("hasRole('CHU_PHONG_KHAM')")
    public ApiResponse<WeekCopyDto> copyPreviousWeek(@Valid @RequestBody WeekCopyRequest request) {
        return ApiResponse.success(workScheduleService.copyPreviousWeek(request));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('CHU_PHONG_KHAM')")
    public ApiResponse<ScheduleChangeDto> update(@PathVariable Integer id,
            @Valid @RequestBody WorkScheduleUpdateRequest request) {
        return ApiResponse.success(workScheduleService.update(id, request));
    }

    @PutMapping("/tuan")
    @PreAuthorize("hasRole('CHU_PHONG_KHAM')")
    public ApiResponse<List<WorkScheduleDto>> saveWeek(@Valid @RequestBody WeekScheduleRequest request) {
        return ApiResponse.success(workScheduleService.saveWeek(request));
    }
}
