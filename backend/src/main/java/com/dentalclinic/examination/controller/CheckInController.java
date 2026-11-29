package com.dentalclinic.examination.controller;

import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.examination.dto.CreateExamRecordRequest;
import com.dentalclinic.examination.dto.CheckInDto;
import com.dentalclinic.examination.service.CheckInService;
import com.dentalclinic.security.UserPrincipal;

// Màn tiếp nhận của nhân viên
@RestController
@RequiredArgsConstructor
public class CheckInController {
    private final CheckInService checkInService;

    @GetMapping("/tiep-nhan")
    @PreAuthorize("hasRole('NHAN_VIEN')")
    public ApiResponse<List<CheckInDto>> list(
            @RequestParam(name = "ngay", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ApiResponse.success(checkInService.list(date));
    }

    @PostMapping("/ho-so-kham")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('NHAN_VIEN')")
    public ApiResponse<CheckInDto> checkIn(@Valid @RequestBody CreateExamRecordRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(checkInService.checkIn(request.getAppointmentId(), user));
    }
}
