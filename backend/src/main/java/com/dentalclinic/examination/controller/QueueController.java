package com.dentalclinic.examination.controller;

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
import com.dentalclinic.examination.dto.StatusChangeRequest;
import com.dentalclinic.examination.dto.QueueItemDto;
import com.dentalclinic.examination.service.QueueService;
import com.dentalclinic.security.UserPrincipal;

// Hàng chờ khám của bác sĩ
@RestController
@RequiredArgsConstructor
public class QueueController {
    private final QueueService queueService;

    @GetMapping("/bac-si/me/hang-cho")
    @PreAuthorize("hasRole('BAC_SI')")
    public ApiResponse<List<QueueItemDto>> myQueue(
            @RequestParam(name = "ngay", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(queueService.myQueue(date, user));
    }

    @PatchMapping("/lich-hen/{id}/trang-thai")
    @PreAuthorize("hasRole('BAC_SI')")
    public ApiResponse<QueueItemDto> changeStatus(@PathVariable Integer id,
            @Valid @RequestBody StatusChangeRequest request, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(queueService.changeStatus(id, request.getStatus(), user));
    }
}
