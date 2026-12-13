package com.dentalclinic.account.dto;

import java.time.LocalDate;
import com.dentalclinic.account.entity.Staff;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.EmploymentStatus;
import com.dentalclinic.account.entity.AccountStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class StaffDto {
    private final Integer staffId;
    private final Integer accountId;
    private final String username;
    private final String fullName;
    private final String phone;
    private final String email;
    private final LocalDate hireDate;
    private final String avatarUrl;
    private final EmploymentStatus employmentStatus;
    private final AccountStatus accountStatus;

    public static StaffDto of(Staff staff) {
        Account account = staff.getAccount();
        return new StaffDto(staff.getStaffId(), account.getAccountId(), account.getUsername(),
                staff.getFullName(), account.getPhone(), account.getEmail(), staff.getHireDate(),
                staff.getAvatarUrl(), staff.getEmploymentStatus(), account.getStatus());
    }
}
