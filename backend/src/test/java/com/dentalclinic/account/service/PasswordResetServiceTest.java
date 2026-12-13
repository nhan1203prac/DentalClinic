package com.dentalclinic.account.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.AccountStatus;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.account.repository.AccountRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.security.JwtService;

class PasswordResetServiceTest {
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final PasswordResetMailer mailer = mock(PasswordResetMailer.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final JwtService jwt = new JwtService("khoa-bi-mat-chi-dung-cho-unit-test-0123456789", 30, 7);
    private final Account account = new Account();
    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.invokeMethod(jwt, "init");
        account.setAccountId(1);
        account.setUsername("bn");
        account.setEmail("bn@example.com");
        account.setRole(Role.benh_nhan);
        account.setStatus(AccountStatus.hoat_dong);
        account.setPassword(encoder.encode("matkhaucu"));
        when(accounts.findByEmail("bn@example.com")).thenReturn(Optional.of(account));
        when(accounts.findById(1)).thenReturn(Optional.of(account));
        Clock clock = Clock.fixed(Instant.parse("2026-12-13T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        service = new PasswordResetService(accounts, encoder, jwt, mailer, clock);
    }

    private String sentToken() {
        ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
        verify(mailer).send(any(), any(), token.capture(), anyLong());
        return token.getValue();
    }

    @Test
    void linkWorksOnlyOnce() {
        service.request("bn@example.com");
        String token = sentToken();

        service.reset(token, "matkhaumoi");

        assertTrue(encoder.matches("matkhaumoi", account.getPassword()));
        assertThrows(AppException.class, () -> service.reset(token, "lankhac1"));
    }

    @Test
    void secondRequestWithinAMinuteSendsNothing() {
        service.request("bn@example.com");
        service.request("bn@example.com");

        verify(mailer, times(1)).send(anyString(), anyString(), anyString(), anyLong());
    }

    @Test
    void lockedOrUnknownAccountGetsNoMail() {
        account.setStatus(AccountStatus.khoa);
        service.request("bn@example.com");
        service.request("khong-co@example.com");

        verify(mailer, never()).send(any(), any(), any(), anyLong());
    }

    @Test
    void accessTokenCannotResetPassword() {
        assertThrows(AppException.class, () -> service.reset(jwt.createAccessToken(account), "matkhaumoi"));
    }
}
