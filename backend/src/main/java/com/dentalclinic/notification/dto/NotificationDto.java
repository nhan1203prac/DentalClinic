package com.dentalclinic.notification.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class NotificationDto {
    private final Integer notificationId;
    // huy_lich hoặc nhac_tai_kham
    private final String type;
    private final String content;
    private final boolean read;
    private final LocalDateTime sentAt;
    private final Integer patientId;
    private final String patientName;
    // Hủy lịch: lịch hẹn bị hủy. Nhắc tái khám: bước cần đặt lịch
    private final Integer appointmentId;
    private final Integer stepId;
}
