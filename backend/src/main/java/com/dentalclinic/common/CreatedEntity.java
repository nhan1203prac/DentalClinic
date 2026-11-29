package com.dentalclinic.common;

import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

// Cho bảng chỉ cần ngày tạo: Hibernate tự điền khi thêm mới và không cho sửa
@Getter
@Setter
@MappedSuperclass
public abstract class CreatedEntity {
    @CreationTimestamp
    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
