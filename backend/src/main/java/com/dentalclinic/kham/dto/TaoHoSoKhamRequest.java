package com.dentalclinic.kham.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TaoHoSoKhamRequest {
    @NotNull(message = "Chưa chọn lịch hẹn")
    private Integer maLichHen;
}
