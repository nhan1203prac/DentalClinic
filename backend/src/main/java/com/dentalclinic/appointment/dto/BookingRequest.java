package com.dentalclinic.appointment.dto;

import java.time.LocalTime;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// BR-24: đặt lịch cho người khám cũ (patientId) hoặc mới (newPatient), đúng một trong hai
@Getter
@Setter
@NoArgsConstructor
public class BookingRequest {
    private Integer patientId;

    @Valid
    private NewPatientRequest newPatient;

    // Tiền sử khai thêm lần này, chỉ thêm mới, không sửa hay xóa tiền sử cũ
    @Valid
    @Size(max = 30, message = "Tối đa 30 mục tiền sử")
    private List<MedicalHistoryRequest> medicalHistories;

    @NotNull(message = "Chưa chọn buổi làm việc")
    private Integer scheduleId;

    @NotNull(message = "Chưa chọn giờ hẹn")
    private LocalTime appointmentTime;

    @Size(max = 500, message = "Lý do khám tối đa 500 ký tự")
    private String reason;

    // Không bắt buộc chọn dịch vụ
    @Size(max = 20, message = "Tối đa 20 dịch vụ")
    private List<Integer> serviceIds;
}
