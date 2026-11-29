package com.dentalclinic.appointment.entity;

import java.time.LocalTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.schedule.entity.WorkSchedule;
import com.dentalclinic.common.AuditableEntity;

// con_hieu_luc là cột sinh của MySQL (BR-21), không map vào entity
@Entity
@Table(name = "LICH_HEN")
@Getter
@Setter
@NoArgsConstructor
public class Appointment extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_lich_hen")
    private Integer appointmentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_benh_nhan", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_lich", nullable = false)
    private WorkSchedule workSchedule;

    @Column(name = "gio_hen", nullable = false)
    private LocalTime appointmentTime;

    @Column(name = "ly_do_kham", length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_lich_hen", nullable = false, length = 20)
    private AppointmentType appointmentType = AppointmentType.kham_moi;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private AppointmentStatus status = AppointmentStatus.da_dat;

    @Column(name = "ghi_chu", columnDefinition = "TEXT")
    private String note;
}
