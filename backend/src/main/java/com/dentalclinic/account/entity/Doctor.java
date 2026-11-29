package com.dentalclinic.account.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "BAC_SI")
@Getter
@Setter
@NoArgsConstructor
public class Doctor extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_bac_si")
    private Integer doctorId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_tai_khoan", nullable = false, unique = true)
    private Account account;

    @Column(name = "ho_ten", nullable = false, length = 100)
    private String fullName;

    @Column(name = "chuyen_mon", length = 100)
    private String specialty;

    @Column(name = "bang_cap")
    private String qualification;

    @Column(name = "gioi_thieu", columnDefinition = "TEXT")
    private String introduction;

    @Column(name = "anh_dai_dien")
    private String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_lam_viec", nullable = false, length = 20)
    private EmploymentStatus employmentStatus = EmploymentStatus.dang_lam;
}
