package com.dentalclinic.account.entity;

import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "NHAN_VIEN")
@Getter
@Setter
@NoArgsConstructor
public class Staff extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_nhan_vien")
    private Integer staffId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_tai_khoan", nullable = false, unique = true)
    private Account account;

    @Column(name = "ho_ten", nullable = false, length = 100)
    private String fullName;

    @Column(name = "ngay_vao_lam")
    private LocalDate hireDate;

    @Column(name = "anh_dai_dien", length = 255)
    private String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_lam_viec", nullable = false, length = 20)
    private EmploymentStatus employmentStatus = EmploymentStatus.dang_lam;
}
