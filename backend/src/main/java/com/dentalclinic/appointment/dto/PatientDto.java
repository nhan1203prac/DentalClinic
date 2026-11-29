package com.dentalclinic.appointment.dto;

import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Người khám của một tài khoản, kèm tiền sử để màn đặt lịch hiện sẵn
@Getter
@AllArgsConstructor
public class PatientDto {
    private final Integer patientId;
    private final String fullName;
    private final LocalDate dateOfBirth;
    private final String gender;
    private final String address;
    private final String relationship;
    private final List<HistoryDto> medicalHistories;

    @Getter
    @AllArgsConstructor
    public static class HistoryDto {
        private final String historyType;
        private final String historyName;
        private final String note;
    }
}
