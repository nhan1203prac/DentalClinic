package com.dentalclinic.assistant.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.common.AuditableEntity;

@Entity
@Table(name = "TAI_LIEU")
@Getter
@Setter
@NoArgsConstructor
public class Document extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_tai_lieu")
    private Integer documentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_tai_khoan", nullable = false)
    private Account account;

    @Column(name = "ten_tai_lieu", nullable = false, length = 200)
    private String documentName;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_tai_lieu", nullable = false, length = 30)
    private DocumentType documentType;

    @Column(name = "duong_dan_file", nullable = false)
    private String filePath;
}
