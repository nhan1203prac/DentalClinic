package com.dentalclinic.benhnhan.entity;

import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.taikhoan.entity.TaiKhoan;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "BENH_NHAN")
@Getter
@Setter
@NoArgsConstructor
public class BenhNhan extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_benh_nhan")
    private Integer maBenhNhan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_tai_khoan", nullable = false)
    private TaiKhoan taiKhoan;

    @Column(name = "ho_ten", nullable = false, length = 100)
    private String hoTen;

    @Column(name = "ngay_sinh", nullable = false)
    private LocalDate ngaySinh;

    @Column(name = "gioi_tinh", length = 10)
    private String gioiTinh;

    @Column(name = "dia_chi")
    private String diaChi;

    @Enumerated(EnumType.STRING)
    @Column(name = "quan_he", length = 20)
    private QuanHe quanHe;
}
