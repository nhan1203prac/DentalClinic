package com.dentalclinic.account.dto;

import com.dentalclinic.account.entity.Doctor;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Thông tin bác sĩ cho khách xem, không có thông tin liên lạc hay tài khoản
@Getter
@AllArgsConstructor
public class DoctorPublicDto {
    private final Integer doctorId;
    private final String fullName;
    private final String specialty;
    private final String qualification;
    private final String introduction;
    private final String avatarUrl;

    public static DoctorPublicDto of(Doctor doctor) {
        return new DoctorPublicDto(doctor.getDoctorId(), doctor.getFullName(), doctor.getSpecialty(),
                doctor.getQualification(), doctor.getIntroduction(), doctor.getAvatarUrl());
    }
}
