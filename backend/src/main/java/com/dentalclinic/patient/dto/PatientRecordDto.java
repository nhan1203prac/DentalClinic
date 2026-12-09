package com.dentalclinic.patient.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import com.dentalclinic.examination.dto.ExamDto;
import com.dentalclinic.treatment.dto.PlanDto;

// Hồ sơ khám bệnh tổng hợp của một người khám
@Getter
@AllArgsConstructor
public class PatientRecordDto {
    private final Integer patientId;
    private final String fullName;
    private final LocalDate dateOfBirth;
    private final String gender;
    private final String address;
    private final List<ExamDto.History> medicalHistories;
    // Các lần khám đã hoàn thành, mới nhất trước
    private final List<Visit> visits;
    // Mỗi răng lấy ghi nhận mới nhất qua các lần khám
    private final List<ExamDto.PreviousTooth> currentTeeth;
    private final List<PlanDto> plans;
    // Lịch hẹn chưa khám từ hôm nay, sớm nhất trước
    private final List<Upcoming> upcomingAppointments;

    @Getter
    @AllArgsConstructor
    public static class Visit {
        private final Integer examRecordId;
        private final Integer appointmentId;
        private final LocalDate appointmentDate;
        private final LocalTime appointmentTime;
        // kham_moi hoặc tai_kham
        private final String appointmentType;
        private final Integer doctorId;
        private final String doctorName;
        private final String reason;
        private final String symptoms;
        private final String diagnosis;
        private final String treatmentContent;
        private final String note;
        private final List<Service> services;
        private final List<ExamDto.Tooth> teeth;
    }

    @Getter
    @AllArgsConstructor
    public static class Upcoming {
        private final Integer appointmentId;
        private final LocalDate appointmentDate;
        private final LocalTime appointmentTime;
        // da_dat hoặc da_den
        private final String status;
        private final String appointmentType;
        private final Integer doctorId;
        private final String doctorName;
        private final String reason;
        private final List<String> services;
    }

    @Getter
    @AllArgsConstructor
    public static class Service {
        private final String serviceName;
        // da_thuc_hien hoặc khong_thuc_hien
        private final String status;
        private final Short toothNumber;
        private final String note;
        // Bước lộ trình mà dòng này thực hiện, nếu có
        private final Integer stepId;
    }
}
