package com.dentalclinic.patient.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "TIEN_SU_BENH")
@Getter
@Setter
@NoArgsConstructor
public class MedicalHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_tien_su")
    private Integer historyId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_benh_nhan", nullable = false)
    private Patient patient;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_tien_su", nullable = false, length = 20)
    private HistoryType historyType;

    @Column(name = "ten_tien_su", nullable = false, length = 150)
    private String historyName;

    @Column(name = "ghi_chu")
    private String note;

    @CreationTimestamp
    @Column(name = "ngay_ghi_nhan", nullable = false, updatable = false)
    private LocalDateTime recordedAt;
}
