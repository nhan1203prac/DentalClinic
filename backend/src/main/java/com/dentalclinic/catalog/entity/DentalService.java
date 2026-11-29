package com.dentalclinic.catalog.entity;

import java.math.BigDecimal;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "DICH_VU")
@Getter
@Setter
@NoArgsConstructor
public class DentalService extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_dich_vu")
    private Integer serviceId;

    @Column(name = "ten_dich_vu", nullable = false, length = 150)
    private String serviceName;

    @Column(name = "mo_ta", columnDefinition = "TEXT")
    private String description;

    @Column(name = "gia", nullable = false, precision = 12, scale = 0)
    private BigDecimal price;

    @Column(name = "thoi_luong")
    private Integer durationMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private ServiceStatus status = ServiceStatus.kich_hoat;
}
