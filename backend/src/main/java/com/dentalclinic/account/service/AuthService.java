package com.dentalclinic.account.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.security.JwtService;
import com.dentalclinic.account.dto.RegisterRequest;
import com.dentalclinic.account.dto.LoginRequest;
import com.dentalclinic.account.dto.AccountDto;
import com.dentalclinic.account.dto.AuthResult;
import com.dentalclinic.account.dto.TokenResponse;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.AccountStatus;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.account.repository.AccountRepository;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AccountService accountService;

    // BR-01: đăng ký chỉ tạo TAI_KHOAN vai trò benh_nhan, mật khẩu băm BCrypt
    public AccountDto register(RegisterRequest request) {
        return AccountDto.of(accountService.create(request, Role.benh_nhan));
    }

    public AuthResult login(LoginRequest request) {
        Account account = accountRepository.findByUsername(request.getUsername().trim())
                .filter(found -> passwordEncoder.matches(request.getPassword(), found.getPassword()))
                .orElseThrow(() -> new AppException(ResponseCode.INVALID_CREDENTIALS));
        checkLocked(account);
        return buildToken(account);
    }

    public AuthResult refresh(String refreshToken) {
        Integer accountId = jwtService.accountIdFromRefresh(refreshToken);
        Account account = accountId == null ? null : accountRepository.findById(accountId).orElse(null);
        if (account == null) {
            throw new AppException(ResponseCode.INVALID_REFRESH_TOKEN);
        }
        checkLocked(account);
        return buildToken(account);
    }

    public AccountDto getProfile(Integer accountId) {
        return accountRepository.findById(accountId).map(AccountDto::of)
                .orElseThrow(() -> new AppException(ResponseCode.ACCOUNT_NOT_FOUND));
    }

    // BR-05: tài khoản bị khóa không đăng nhập được
    private void checkLocked(Account account) {
        if (account.getStatus() == AccountStatus.khoa) {
            throw new AppException(ResponseCode.ACCOUNT_LOCKED);
        }
    }

    private AuthResult buildToken(Account account) {
        TokenResponse body = new TokenResponse(jwtService.createAccessToken(account), "Bearer",
                jwtService.accessTtlSeconds(), AccountDto.of(account));
        return new AuthResult(body, jwtService.createRefreshToken(account));
    }
}
