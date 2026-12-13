package com.dentalclinic.account.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.CloudinaryProperties;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.security.JwtService;
import com.dentalclinic.account.dto.RegisterRequest;
import com.dentalclinic.account.dto.LoginRequest;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.account.dto.AccountDto;
import com.dentalclinic.account.dto.ChangePasswordRequest;
import com.dentalclinic.account.dto.ContactRequest;
import com.dentalclinic.account.dto.AuthResult;
import com.dentalclinic.account.dto.TokenResponse;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.AccountStatus;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.account.repository.AccountRepository;
import com.dentalclinic.account.repository.DoctorRepository;
import com.dentalclinic.account.repository.StaffRepository;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.entity.Staff;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AccountService accountService;
    private final DoctorRepository doctorRepository;
    private final StaffRepository staffRepository;
    private final CloudinaryProperties cloudinaryProperties;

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
        return accountRepository.findById(accountId).map(this::toDto)
                .orElseThrow(() -> new AppException(ResponseCode.ACCOUNT_NOT_FOUND));
    }

    // Người dùng tự cập nhật thông tin liên lạc của mình (BR-02); tên đăng nhập và vai trò không đổi được
    @Transactional
    public AccountDto updateProfile(Integer accountId, ContactRequest request) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ResponseCode.ACCOUNT_NOT_FOUND));
        accountService.applyContact(account, request);
        return toDto(accountRepository.save(account));
    }

    // Bác sĩ và nhân viên tự đổi ảnh đại diện của mình
    @Transactional
    public AccountDto updateAvatar(Integer accountId, String url) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ResponseCode.ACCOUNT_NOT_FOUND));
        String avatarUrl = cloudinaryProperties.normalizeAvatar(url);
        if (account.getRole() == Role.bac_si) {
            doctorRepository.findByAccount_AccountId(accountId)
                    .orElseThrow(() -> new AppException(ResponseCode.DOCTOR_NOT_FOUND))
                    .setAvatarUrl(avatarUrl);
        } else if (account.getRole() == Role.nhan_vien) {
            staffRepository.findByAccount_AccountId(accountId)
                    .orElseThrow(() -> new AppException(ResponseCode.STAFF_NOT_FOUND))
                    .setAvatarUrl(avatarUrl);
        } else {
            throw new AppException(ResponseCode.FORBIDDEN);
        }
        return AccountDto.of(account, avatarUrl);
    }

    // Phải nhập đúng mật khẩu hiện tại; mật khẩu mới băm BCrypt như lúc đăng ký (BR-01)
    @Transactional
    public void changePassword(Integer accountId, ChangePasswordRequest request) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ResponseCode.ACCOUNT_NOT_FOUND));
        if (!passwordEncoder.matches(request.getCurrentPassword(), account.getPassword())) {
            throw new AppException(ResponseCode.WRONG_CURRENT_PASSWORD);
        }
        account.setPassword(passwordEncoder.encode(request.getNewPassword()));
        accountRepository.save(account);
    }

    private AccountDto toDto(Account account) {
        String avatarUrl = switch (account.getRole()) {
            case bac_si -> doctorRepository.findByAccount_AccountId(account.getAccountId())
                    .map(Doctor::getAvatarUrl).orElse(null);
            case nhan_vien -> staffRepository.findByAccount_AccountId(account.getAccountId())
                    .map(Staff::getAvatarUrl).orElse(null);
            default -> null;
        };
        return AccountDto.of(account, avatarUrl);
    }

    // BR-05: tài khoản bị khóa không đăng nhập được
    private void checkLocked(Account account) {
        if (account.getStatus() == AccountStatus.khoa) {
            throw new AppException(ResponseCode.ACCOUNT_LOCKED);
        }
    }

    private AuthResult buildToken(Account account) {
        TokenResponse body = new TokenResponse(jwtService.createAccessToken(account), "Bearer",
                jwtService.accessTtlSeconds(), toDto(account));
        return new AuthResult(body, jwtService.createRefreshToken(account));
    }
}
