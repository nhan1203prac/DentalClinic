package com.dentalclinic.account.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.AccountStatus;
import com.dentalclinic.account.repository.AccountRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.security.JwtService;

// Quên mật khẩu qua email: mỗi email chỉ thuộc một tài khoản (BR-02)
@Service
@RequiredArgsConstructor
public class PasswordResetService {
    // Chặn bấm liên tục làm ngập hộp thư người khác
    private static final Duration RESEND_AFTER = Duration.ofSeconds(60);

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final PasswordResetMailer mailer;
    private final Clock clock;
    private final Map<Integer, Instant> lastSent = new ConcurrentHashMap<>();

    // Không báo lỗi khi email không thuộc tài khoản nào hay tài khoản bị khóa: tránh dò email đã đăng ký
    public void request(String email) {
        accountRepository.findByEmail(email.trim())
                .filter(a -> a.getStatus() == AccountStatus.hoat_dong)
                .filter(this::allowSend)
                .ifPresent(a -> mailer.send(a.getEmail(), a.getUsername(), jwtService.createResetToken(a),
                        jwtService.resetTtlMinutes()));
    }

    @Transactional
    public void reset(String token, String newPassword) {
        Integer accountId = jwtService.accountIdFromReset(token);
        Account account = accountId == null ? null : accountRepository.findById(accountId).orElse(null);
        if (account == null || account.getStatus() != AccountStatus.hoat_dong
                || !jwtService.matchesPassword(token, account)) {
            throw new AppException(ResponseCode.INVALID_RESET_TOKEN);
        }
        account.setPassword(passwordEncoder.encode(newPassword));
        accountRepository.save(account);
    }

    private boolean allowSend(Account account) {
        Instant now = clock.instant();
        Instant previous = lastSent.get(account.getAccountId());
        if (previous != null && previous.plus(RESEND_AFTER).isAfter(now)) {
            return false;
        }
        lastSent.put(account.getAccountId(), now);
        return true;
    }
}
