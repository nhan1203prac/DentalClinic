package com.dentalclinic.lichlamviec.entity;

import java.time.LocalDate;
import java.time.LocalTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.taikhoan.entity.BacSi;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "LICH_LAM_VIEC")
@Getter
@Setter
@NoArgsConstructor
public class LichLamViec extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_lich")
    private Integer maLich;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_bac_si", nullable = false)
    private BacSi bacSi;

    @Column(name = "ngay", nullable = false)
    private LocalDate ngay;

    @Column(name = "gio_bat_dau", nullable = false)
    private LocalTime gioBatDau;

    @Column(name = "gio_ket_thuc", nullable = false)
    private LocalTime gioKetThuc;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiLich trangThai = TrangThaiLich.lam_viec;

    @Column(name = "ghi_chu")
    private String ghiChu;
}
