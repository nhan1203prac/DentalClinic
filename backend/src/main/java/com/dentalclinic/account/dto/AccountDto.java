package com.dentalclinic.account.dto;

import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.AccountStatus;
import com.dentalclinic.account.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AccountDto {
    private final Integer accountId;
    private final String username;
    private final String phone;
    private final String email;
    private final Role role;
    private final AccountStatus status;
    // Chỉ bác sĩ và nhân viên có ảnh
    private final String avatarUrl;

    public static AccountDto of(Account account) {
        return of(account, null);
    }

    public static AccountDto of(Account account, String avatarUrl) {
        return new AccountDto(account.getAccountId(), account.getUsername(), account.getPhone(),
                account.getEmail(), account.getRole(), account.getStatus(), avatarUrl);
    }
}
