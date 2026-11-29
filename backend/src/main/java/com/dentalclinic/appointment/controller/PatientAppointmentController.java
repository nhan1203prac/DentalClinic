package com.dentalclinic.appointment.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.appointment.dto.AppointmentDto;
import com.dentalclinic.appointment.service.PatientAppointmentService;
import com.dentalclinic.security.UserPrincipal;

// Lịch khám của bệnh nhân: xem và tự hủy
@RestController
@RequiredArgsConstructor
public class PatientAppointmentController {
    private final PatientAppointmentService patientAppointmentService;

    @GetMapping("/me/lich-hen")
    @PreAuthorize("hasRole('BENH_NHAN')")
    public ApiResponse<List<AppointmentDto>> myAppointments(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(patientAppointmentService.myAppointments(user));
    }

    @PatchMapping("/lich-hen/{id}/huy")
    @PreAuthorize("hasRole('BENH_NHAN')")
    public ApiResponse<AppointmentDto> cancel(@PathVariable Integer id, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(patientAppointmentService.cancel(id, user));
    }
}
