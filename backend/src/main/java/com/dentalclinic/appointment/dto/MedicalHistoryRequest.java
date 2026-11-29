package com.dentalclinic.appointment.dto;

import com.dentalclinic.patient.entity.HistoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MedicalHistoryRequest {
    @NotNull(message = "Chưa chọn loại tiền sử")
    private HistoryType historyType;

    @NotBlank(message = "Tên tiền sử không được để trống")
    @Size(max = 150, message = "Tên tiền sử tối đa 150 ký tự")
    private String historyName;

    @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
    private String note;
}
