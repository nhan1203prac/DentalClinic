package com.dentalclinic.notification.service;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// Gửi email thông báo, cấu hình ở app.mail.*. Tài khoản gửi thư (spring.mail.username, spring.mail.password)
// đặt trong application-local.properties, không ghi vào code
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.mail")
public class MailProperties {
    // Mặc định tắt; bật khi đã cấu hình tài khoản gửi thư
    private boolean enabled = false;
    // Địa chỉ hiển thị ở mục "Từ"; Gmail luôn dùng địa chỉ của tài khoản đăng nhập SMTP
    private String from = "";
    // Gốc đường dẫn của giao diện, dùng làm liên kết trong email
    private String baseUrl = "http://localhost:5173";
}
