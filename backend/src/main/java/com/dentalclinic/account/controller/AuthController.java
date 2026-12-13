package com.dentalclinic.account.controller;

import com.dentalclinic.common.ApiResponse;
import com.dentalclinic.security.JwtService;
import com.dentalclinic.security.UserPrincipal;
import com.dentalclinic.account.dto.AuthResult;
import com.dentalclinic.account.dto.RegisterRequest;
import com.dentalclinic.account.dto.LoginRequest;
import com.dentalclinic.account.dto.AccountDto;
import com.dentalclinic.account.dto.TokenResponse;
import com.dentalclinic.account.service.AuthService;
import com.dentalclinic.account.service.PasswordResetService;
import com.dentalclinic.account.dto.ForgotPasswordRequest;
import com.dentalclinic.account.dto.ResetPasswordRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private static final String REFRESH_COOKIE = "refresh_token";
    // Cookie chỉ được gửi kèm các request tới /api/auth/*
    private static final String COOKIE_PATH = "/api/auth";

    private final AuthService authService;
    private final JwtService jwtService;
    private final PasswordResetService passwordResetService;

    @Value("${app.jwt.cookie-secure}")
    private boolean cookieSecure;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AccountDto> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<TokenResponse>> login(@Valid @RequestBody LoginRequest request) {
        return withRefreshCookie(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenResponse>> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        return withRefreshCookie(authService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout() {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .body(ApiResponse.success());
    }

    @PostMapping("/quen-mat-khau")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.request(request.getEmail());
        return ApiResponse.success();
    }

    @PostMapping("/dat-lai-mat-khau")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.reset(request.getToken(), request.getNewPassword());
        return ApiResponse.success();
    }

    @GetMapping("/me")
    public ApiResponse<AccountDto> me(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(authService.getProfile(user.getAccountId()));
    }

    private ResponseEntity<ApiResponse<TokenResponse>> withRefreshCookie(AuthResult result) {
        ResponseCookie cookie = cookie(result.getRefreshToken(), Duration.ofSeconds(jwtService.refreshTtlSeconds()));
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.success(result.getBody()));
    }

    // SameSite=Strict chặn CSRF cho /auth/refresh; localhost khác cổng vẫn cùng site nên dev chạy được
    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true).secure(cookieSecure).sameSite("Strict")
                .path(COOKIE_PATH).maxAge(maxAge).build();
    }
}
