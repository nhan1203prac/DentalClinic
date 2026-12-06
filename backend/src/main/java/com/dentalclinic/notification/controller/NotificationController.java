package com.dentalclinic.notification.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.notification.dto.NotificationDto;
import com.dentalclinic.notification.dto.NotificationListDto;
import com.dentalclinic.notification.service.NotificationService;
import com.dentalclinic.security.UserPrincipal;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('BENH_NHAN')")
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping("/me/thong-bao")
    public ApiResponse<NotificationListDto> list(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(notificationService.list(user));
    }

    @PatchMapping("/thong-bao/{id}/da-doc")
    public ApiResponse<NotificationDto> markRead(@PathVariable Integer id, @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(notificationService.markRead(id, user));
    }

    @PatchMapping("/me/thong-bao/da-doc-tat-ca")
    public ApiResponse<Integer> markAllRead(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(notificationService.markAllRead(user));
    }
}
