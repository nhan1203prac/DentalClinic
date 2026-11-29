package com.dentalclinic.examination.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.account.entity.Staff;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "HO_SO_KHAM")
@Getter
@Setter
@NoArgsConstructor
public class ExamRecord extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_ho_so_kham")
    private Integer examRecordId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_lich_hen", nullable = false, unique = true)
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_nhan_vien", nullable = false)
    private Staff staff;

    @CreationTimestamp
    @Column(name = "ngay_kham", nullable = false, updatable = false)
    private LocalDateTime examinedAt;

    @Column(name = "so_thu_tu", nullable = false)
    private Integer queueNumber;

    @Column(name = "trieu_chung", columnDefinition = "TEXT")
    private String symptoms;

    @Column(name = "chan_doan", columnDefinition = "TEXT")
    private String diagnosis;

    @Column(name = "noi_dung_dieu_tri", columnDefinition = "TEXT")
    private String treatmentContent;

    @Column(name = "ghi_chu", columnDefinition = "TEXT")
    private String note;
}
