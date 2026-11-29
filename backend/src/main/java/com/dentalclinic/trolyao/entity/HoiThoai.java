package com.dentalclinic.trolyao.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.benhnhan.entity.BenhNhan;
import com.dentalclinic.taikhoan.entity.TaiKhoan;
import com.dentalclinic.common.CreatedEntity;

@Entity
@Table(name = "HOI_THOAI")
@Getter
@Setter
@NoArgsConstructor
public class HoiThoai extends CreatedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_hoi_thoai")
    private Integer maHoiThoai;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_tai_khoan", nullable = false)
    private TaiKhoan taiKhoan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_benh_nhan")
    private BenhNhan benhNhan;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_chuc_nang", nullable = false, length = 30)
    private LoaiChucNang loaiChucNang;

    @Column(name = "tieu_de", length = 200)
    private String tieuDe;
}
