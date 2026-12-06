package com.dentalclinic.notification.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class NotificationListDto {
    // Đếm toàn bộ chưa đọc, không chỉ trong danh sách trả về
    private final long unreadCount;
    private final List<NotificationDto> items;
}
