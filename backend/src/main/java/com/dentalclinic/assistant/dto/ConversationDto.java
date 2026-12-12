package com.dentalclinic.assistant.dto;

import java.time.LocalDateTime;

// featureType: tra_cuu_tai_lieu, tom_tat_ho_so, phan_tich_trieu_chung; patientId chỉ có ở hai loại sau (BR-63)
public record ConversationDto(Integer conversationId, String title, String featureType, Integer patientId,
        LocalDateTime createdAt) {
}
