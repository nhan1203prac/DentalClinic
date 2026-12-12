package com.dentalclinic.assistant.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

// Một tài liệu trong trang quản lý
@Getter
@AllArgsConstructor
public class DocumentDto {
    private final Integer documentId;
    private final String documentName;
    // quy_trinh, huong_dan_ky_thuat, phac_do, bang_gia, chinh_sach
    private final String documentType;
    // pdf hoặc docx
    private final String fileType;
    private final String uploadedBy;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    // Số đoạn đã nạp vào kho vector; 0 nghĩa là đã gỡ khỏi tra cứu (tài liệu đã được trích dẫn nên còn giữ);
    // null khi kho vector chưa sẵn sàng
    private final Integer chunkCount;
}
