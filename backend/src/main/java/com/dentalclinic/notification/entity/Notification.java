package com.dentalclinic.notification.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.treatment.entity.TreatmentStep;

// BR-50: đúng một trong hai (appointment hoặc buoc) theo loại thông báo
@Entity
@Table(name = "THONG_BAO")
@Getter
@Setter
@NoArgsConstructor
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_thong_bao")
    private Integer notificationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_lich_hen")
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_buoc")
    private TreatmentStep step;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_thong_bao", nullable = false, length = 30)
    private NotificationType notificationType;

    @Column(name = "noi_dung", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "da_doc", nullable = false)
    private Boolean read = false;

    @CreationTimestamp
    @Column(name = "thoi_gian_gui", nullable = false, updatable = false)
    private LocalDateTime sentAt;
}
