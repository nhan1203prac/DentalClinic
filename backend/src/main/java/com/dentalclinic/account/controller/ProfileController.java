package com.dentalclinic.account.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.dentalclinic.account.dto.AccountDto;
import com.dentalclinic.account.dto.AvatarRequest;
import com.dentalclinic.account.dto.ChangePasswordRequest;
import com.dentalclinic.account.dto.ContactRequest;
import com.dentalclinic.account.service.AuthService;
import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.security.UserPrincipal;

// Tài khoản của chính người đăng nhập, mọi vai trò (SecurityConfig đã yêu cầu đăng nhập cho các đường dẫn còn lại)
@RestController
@RequestMapping("/me")
@RequiredArgsConstructor
public class ProfileController {
    private final AuthService authService;

    @PutMapping
    public ApiResponse<AccountDto> update(@Valid @RequestBody ContactRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(authService.updateProfile(user.getAccountId(), request));
    }

    @PutMapping("/anh-dai-dien")
    @PreAuthorize("hasAnyRole('BAC_SI', 'NHAN_VIEN')")
    public ApiResponse<AccountDto> updateAvatar(@RequestBody AvatarRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(authService.updateAvatar(user.getAccountId(), request.getAvatarUrl()));
    }

    @PutMapping("/mat-khau")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        authService.changePassword(user.getAccountId(), request);
        return ApiResponse.success();
    }
}
