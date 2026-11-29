package com.dentalclinic.account.dto;

import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.entity.EmploymentStatus;
import com.dentalclinic.account.entity.AccountStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DoctorDto {
    private final Integer doctorId;
    private final Integer accountId;
    private final String username;
    private final String fullName;
    private final String phone;
    private final String email;
    private final String specialty;
    private final String qualification;
    private final String introduction;
    private final String avatarUrl;
    private final EmploymentStatus employmentStatus;
    private final AccountStatus accountStatus;

    public static DoctorDto of(Doctor doctor) {
        Account account = doctor.getAccount();
        return new DoctorDto(doctor.getDoctorId(), account.getAccountId(), account.getUsername(),
                doctor.getFullName(), account.getPhone(), account.getEmail(), doctor.getSpecialty(),
                doctor.getQualification(), doctor.getIntroduction(), doctor.getAvatarUrl(), doctor.getEmploymentStatus(),
                account.getStatus());
    }
}
