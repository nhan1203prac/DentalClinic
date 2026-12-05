package com.dentalclinic.examination.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Một dòng của màn tiếp nhận; examRecordId và queueNumber là null khi chưa tiếp nhận
@Getter
@AllArgsConstructor
public class CheckInDto {
    private final Integer appointmentId;
    private final LocalDate appointmentDate;
    private final LocalTime appointmentTime;
    private final String status;
    private final Integer patientId;
    private final String patientName;
    private final LocalDate dateOfBirth;
    private final String phone;
    private final Integer doctorId;
    private final String doctorName;
    private final String reason;
    private final List<String> services;
    private final Integer examRecordId;
    private final Integer queueNumber;
    // Buổi làm việc đã chuyển nghỉ: không tiếp nhận được, phải hủy lịch
    private final boolean doctorOff;
}
