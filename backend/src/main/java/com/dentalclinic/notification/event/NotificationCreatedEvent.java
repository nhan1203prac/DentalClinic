package com.dentalclinic.notification.event;

// Phát ra khi đã lưu một thông báo; email chỉ gửi sau khi giao dịch đã commit
public record NotificationCreatedEvent(Integer notificationId) {
}
