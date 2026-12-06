package com.dentalclinic.appointment.controller;

import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.appointment.dto.AppointmentDto;
import com.dentalclinic.appointment.dto.ReExamRequest;
import com.dentalclinic.appointment.dto.ReExamStepDto;
import com.dentalclinic.appointment.service.ReExamService;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.security.UserPrincipal;

// Bệnh nhân đặt lịch tái khám theo từng bước của lộ trình
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('BENH_NHAN')")
public class ReExamController {
    private final ReExamService reExamService;

    @GetMapping("/me/buoc-can-tai-kham")
    public ApiResponse<List<ReExamStepDto>> pendingSteps(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(reExamService.pendingSteps(user));
    }

    @PostMapping("/lich-hen/tai-kham")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AppointmentDto> book(@Valid @RequestBody ReExamRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(reExamService.book(request, user));
    }
}
