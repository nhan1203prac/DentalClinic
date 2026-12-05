package com.dentalclinic.schedule.entity;

import java.time.LocalDate;
import java.time.LocalTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "LICH_LAM_VIEC")
@Getter
@Setter
@NoArgsConstructor
public class WorkSchedule extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_lich")
    private Integer scheduleId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_bac_si", nullable = false)
    private Doctor doctor;

    @Column(name = "ngay", nullable = false)
    private LocalDate workDate;

    @Column(name = "gio_bat_dau", nullable = false)
    private LocalTime startTime;

    @Column(name = "gio_ket_thuc", nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private ScheduleStatus status = ScheduleStatus.lam_viec;

    @Column(name = "ghi_chu")
    private String note;

    // BR-15: khung khám bắt đầu lúc time có còn nằm trọn trong buổi đang làm việc hay không
    public boolean covers(LocalTime time, int slotMinutes) {
        return status == ScheduleStatus.lam_viec && !time.isBefore(startTime)
                && !time.plusMinutes(slotMinutes).isAfter(endTime);
    }
}
