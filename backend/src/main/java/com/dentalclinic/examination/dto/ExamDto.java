package com.dentalclinic.examination.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import com.dentalclinic.treatment.dto.PlanDto;

// Toàn bộ dữ liệu của màn khám
@Getter
@AllArgsConstructor
public class ExamDto {
    private final Integer examRecordId;
    private final Integer appointmentId;
    private final Integer queueNumber;
    private final LocalDate appointmentDate;
    private final LocalTime appointmentTime;
    private final String status;
    // Đã hoàn thành nhưng còn được sửa phần ghi chép (trong ngày khám, BR-33)
    private final boolean correctable;
    private final String reason;

    private final Integer patientId;
    private final String patientName;
    private final LocalDate dateOfBirth;
    private final String gender;
    private final String address;
    private final List<History> medicalHistories;

    private final String symptoms;
    private final String diagnosis;
    private final String treatmentContent;
    private final String note;
    private final List<Detail> details;
    // Sơ đồ răng đánh dấu trong lần khám này, và tình trạng mới nhất của từng răng từ các lần khám trước
    private final List<Tooth> teeth;
    private final List<PreviousTooth> previousTeeth;
    // Lộ trình điều trị của người khám, gồm cả lộ trình do bác sĩ khác lập
    private final List<PlanDto> plans;

    @Getter
    @AllArgsConstructor
    public static class History {
        private final Integer historyId;
        private final String historyType;
        private final String historyName;
        private final String note;
        private final LocalDateTime recordedAt;
    }

    @Getter
    @AllArgsConstructor
    public static class Tooth {
        private final Short toothNumber;
        private final String condition;
        private final String note;
    }

    @Getter
    @AllArgsConstructor
    public static class PreviousTooth {
        private final Short toothNumber;
        private final String condition;
        private final String note;
        private final LocalDate examDate;
    }

    @Getter
    @AllArgsConstructor
    public static class Detail {
        private final Integer detailId;
        private final Integer serviceId;
        private final String serviceName;
        private final String status;
        private final Short toothNumber;
        private final String note;
        private final Integer stepId;
    }
}
