package com.dentalclinic.kham.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Một lượt trong hàng chờ của bác sĩ
@Getter
@AllArgsConstructor
public class HangChoDto {
    private final Integer maLichHen;
    private final Integer maHoSoKham;
    private final Integer soThuTu;
    private final LocalDate ngay;
    private final LocalTime gioHen;
    private final String trangThai;
    private final Integer maBenhNhan;
    private final String tenBenhNhan;
    private final LocalDate ngaySinh;
    private final String gioiTinh;
    private final String lyDoKham;
    private final List<String> dichVu;
}
