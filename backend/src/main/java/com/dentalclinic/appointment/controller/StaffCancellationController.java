package com.dentalclinic.appointment.controller;

import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
import com.dentalclinic.security.UserPrincipal;

@RestController
@RequestMapping("/lich-hen")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('NHAN_VIEN', 'BAC_SI')")
public class StaffCancellationController {
    private final StaffCancellationService staffCancellationService;

    @GetMapping("/can-huy")
    public ApiResponse<List<AffectedBookingDto>> affected(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(staffCancellationService.listAffected(user));
    }

    @PatchMapping("/{id}/huy-boi-nhan-vien")
    public ApiResponse<AffectedBookingDto> cancel(@PathVariable Integer id,
            @Valid @RequestBody(required = false) StaffCancelRequest request, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(staffCancellationService.cancel(id, request, user));
    }
}
