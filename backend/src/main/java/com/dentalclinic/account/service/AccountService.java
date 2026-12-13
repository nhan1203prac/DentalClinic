package com.dentalclinic.account.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;
import com.dentalclinic.account.dto.ContactRequest;
import com.dentalclinic.account.dto.AccountDto;
import com.dentalclinic.account.dto.NewAccountRequest;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.AccountStatus;
import com.dentalclinic.account.entity.Role;
import com.dentalclinic.account.repository.AccountRepository;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    // BR-01, BR-04: mật khẩu băm BCrypt, tên đăng nhập không trùng
    public Account create(NewAccountRequest request, Role role) {
        String username = request.getUsername().trim();
        if (accountRepository.existsByUsername(username)) {
            throw duplicateUsername();
        }
        Account account = new Account();
        account.setUsername(username);
        account.setPassword(passwordEncoder.encode(request.getPassword()));
        account.setRole(role);
        applyContact(account, request);
        try {
            return accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException e) {
            // hai yêu cầu cùng tên hoặc cùng email chạy song song, UNIQUE của CSDL chặn người sau
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains("UQ_TAI_KHOAN_email")) {
                throw new AppException(ResponseCode.EMAIL_ALREADY_EXISTS);
            }
            throw duplicateUsername();
        }
    }

    public void applyContact(Account account, ContactRequest contact) {
        String email = contact.getEmail() == null || contact.getEmail().isBlank() ? null : contact.getEmail().trim();
        // BR-02: mỗi email chỉ thuộc một tài khoản
        if (email != null && (account.getAccountId() == null
                ? accountRepository.existsByEmail(email)
                : accountRepository.existsByEmailAndAccountIdNot(email, account.getAccountId()))) {
            throw new AppException(ResponseCode.EMAIL_ALREADY_EXISTS);
        }
        account.setPhone(contact.getPhone());
        account.setEmail(email);
    }

    // BR-05: khóa chỉ áp dụng cho nhân viên và bác sĩ, không khóa chủ phòng khám hay bệnh nhân
    public AccountDto setLocked(Integer accountId, boolean locked) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ResponseCode.ACCOUNT_NOT_FOUND));
        if (account.getRole() != Role.nhan_vien && account.getRole() != Role.bac_si) {
            throw new AppException(ResponseCode.ACCOUNT_LOCK_NOT_ALLOWED);
        }
        account.setStatus(locked ? AccountStatus.khoa : AccountStatus.hoat_dong);
        return AccountDto.of(accountRepository.save(account));
    }

    private AppException duplicateUsername() {
        return new AppException(ResponseCode.USERNAME_ALREADY_EXISTS);
    }
}
