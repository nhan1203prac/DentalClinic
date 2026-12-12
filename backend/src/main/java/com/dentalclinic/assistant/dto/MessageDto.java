package com.dentalclinic.assistant.dto;

import java.time.LocalDateTime;
import java.util.List;

// sender: nguoi_dung hoặc tro_ly
public record MessageDto(Integer messageId, String sender, String content, LocalDateTime sentAt,
        List<CitationDto> citations) {
}
