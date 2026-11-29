package com.dentalclinic.examination.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Một lượt trong hàng chờ của bác sĩ
@Getter
@AllArgsConstructor
public class QueueItemDto {
    private final Integer appointmentId;
    private final Integer examRecordId;
    private final Integer queueNumber;
    private final LocalDate appointmentDate;
    private final LocalTime appointmentTime;
    private final String status;
    private final Integer patientId;
    private final String patientName;
    private final LocalDate dateOfBirth;
    private final String gender;
    private final String reason;
    private final List<String> services;
}
