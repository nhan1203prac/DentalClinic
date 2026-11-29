package com.dentalclinic.treatment.entity;

import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.catalog.entity.DentalService;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "BUOC_DIEU_TRI")
@Getter
@Setter
@NoArgsConstructor
public class TreatmentStep extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_buoc")
    private Integer stepId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_lo_trinh", nullable = false)
    private TreatmentPlan treatmentPlan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_dich_vu")
    private DentalService dentalService;

    @Column(name = "thu_tu", nullable = false)
    private Integer stepOrder;

    @Column(name = "noi_dung", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "ngay_du_kien")
    private LocalDate plannedDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private StepStatus status = StepStatus.chua_thuc_hien;
}
