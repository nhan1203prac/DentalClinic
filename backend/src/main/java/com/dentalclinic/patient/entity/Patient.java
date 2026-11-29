package com.dentalclinic.patient.entity;

import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "BENH_NHAN")
@Getter
@Setter
@NoArgsConstructor
public class Patient extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_benh_nhan")
    private Integer patientId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_tai_khoan", nullable = false)
    private Account account;

    @Column(name = "ho_ten", nullable = false, length = 100)
    private String fullName;

    @Column(name = "ngay_sinh", nullable = false)
    private LocalDate dateOfBirth;

    @Column(name = "gioi_tinh", length = 10)
    private String gender;

    @Column(name = "dia_chi")
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "quan_he", length = 20)
    private Relationship relationship;
}
