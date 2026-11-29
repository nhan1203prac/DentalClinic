package com.dentalclinic.kham.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Một dòng của màn tiếp nhận; maHoSoKham và soThuTu là null khi chưa tiếp nhận
@Getter
@AllArgsConstructor
public class TiepNhanDto {
    private final Integer maLichHen;
    private final LocalDate ngay;
    private final LocalTime gioHen;
    private final String trangThai;
    private final Integer maBenhNhan;
    private final String tenBenhNhan;
    private final LocalDate ngaySinh;
    private final String soDienThoai;
    private final Integer maBacSi;
    private final String tenBacSi;
    private final String lyDoKham;
    private final List<String> dichVu;
    private final Integer maHoSoKham;
    private final Integer soThuTu;
}
