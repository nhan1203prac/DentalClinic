package com.dentalclinic.appointment.controller;

import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.appointment.dto.AffectedBookingDto;
import com.dentalclinic.appointment.dto.StaffCancelRequest;
import com.dentalclinic.appointment.service.StaffCancellationService;
import com.dentalclinic.common.ApiResponse;

@RestController
@RequestMapping("/lich-hen")
@RequiredArgsConstructor
@PreAuthorize("hasRole('NHAN_VIEN')")
public class StaffCancellationController {
    private final StaffCancellationService staffCancellationService;

    @GetMapping("/can-huy")
    public ApiResponse<List<AffectedBookingDto>> affected() {
        return ApiResponse.success(staffCancellationService.listAffected());
    }

    @PatchMapping("/{id}/huy-boi-nhan-vien")
    public ApiResponse<AffectedBookingDto> cancel(@PathVariable Integer id,
            @Valid @RequestBody(required = false) StaffCancelRequest request) {
        return ApiResponse.success(staffCancellationService.cancel(id, request));
    }
}
