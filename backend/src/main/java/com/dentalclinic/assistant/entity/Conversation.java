package com.dentalclinic.assistant.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dentalclinic.patient.entity.Patient;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.common.CreatedEntity;

@Entity
@Table(name = "HOI_THOAI")
@Getter
@Setter
@NoArgsConstructor
public class Conversation extends CreatedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ma_hoi_thoai")
    private Integer conversationId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ma_tai_khoan", nullable = false)
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_benh_nhan")
    private Patient patient;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_chuc_nang", nullable = false, length = 30)
    private FeatureType featureType;

    @Column(name = "tieu_de", length = 200)
    private String title;
}
