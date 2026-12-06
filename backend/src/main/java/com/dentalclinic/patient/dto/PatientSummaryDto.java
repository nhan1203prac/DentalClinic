package com.dentalclinic.patient.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Một dòng kết quả tra cứu người khám
@Getter
@AllArgsConstructor
public class PatientSummaryDto {
    private final Integer patientId;
    private final String fullName;
    private final LocalDate dateOfBirth;
    private final String gender;
    // Số điện thoại nằm ở tài khoản đặt lịch (BR-02)
    private final String phone;
    // Số lần khám đã hoàn thành và ngày khám gần nhất (null nếu chưa khám lần nào)
    private final long visitCount;
    private final LocalDate lastVisitDate;
}
