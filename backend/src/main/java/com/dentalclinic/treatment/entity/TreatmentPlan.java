package com.dentalclinic.treatment.entity;

import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "LO_TRINH_DIEU_TRI")
@Getter
@Setter
@NoArgsConstructor
public class TreatmentPlan extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_lo_trinh")
    private Integer planId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_benh_nhan", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_bac_si", nullable = false)
    private Doctor doctor;

    @Column(name = "ten_lo_trinh", nullable = false, length = 150)
    private String planName;

    @Column(name = "ngay_bat_dau", nullable = false)
    private LocalDate startDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private PlanStatus status = PlanStatus.dang_thuc_hien;
}
