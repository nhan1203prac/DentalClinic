package com.dentalclinic.common;

import java.time.LocalDateTime;
import org.hibernate.annotations.UpdateTimestamp;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

// Cho bảng có bản ghi được sửa sau khi tạo: thêm ngày cập nhật, Hibernate tự điền khi thêm và khi sửa
@Getter
@Setter
@MappedSuperclass
public abstract class AuditableEntity extends CreatedEntity {
    @UpdateTimestamp
    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime ngayCapNhat;
}
