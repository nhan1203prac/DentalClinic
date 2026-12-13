package com.dentalclinic.account.service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import com.dentalclinic.notification.service.MailProperties;

// Gửi trên luồng riêng để thời gian trả lời không lộ tài khoản có tồn tại hay không.
// Không ghi link vào log vì link đổi được mật khẩu
@Slf4j
@Component
@RequiredArgsConstructor
public class PasswordResetMailer {
    private final ObjectProvider<JavaMailSender> mailSender;
    private final MailProperties properties;

    @Async
    public void send(String to, String username, String token, long minutes) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (!properties.isEnabled() || sender == null) {
            log.warn("Chưa bật gửi email (app.mail.enabled) nên không gửi được link đặt lại mật khẩu");
            return;
        }
        // Token đặt sau dấu # để không bị ghi vào log của máy chủ web
        String link = properties.getBaseUrl().replaceAll("/+$", "") + "/dat-lai-mat-khau#token=" + token;
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            if (!properties.getFrom().isBlank()) {
                helper.setFrom(properties.getFrom());
            }
            helper.setTo(to.trim());
            helper.setSubject("[Phòng khám nha khoa] Đặt lại mật khẩu");
            helper.setText("Có yêu cầu đặt lại mật khẩu cho tài khoản " + username + ".\n\n"
                    + "Mở link sau để đặt mật khẩu mới, link có hạn " + minutes + " phút và chỉ dùng được một lần:\n"
                    + link + "\n\nNếu bạn không yêu cầu, hãy bỏ qua thư này.\n\nPhòng khám nha khoa", false);
            sender.send(message);
            log.info("Đã gửi email đặt lại mật khẩu");
        } catch (Exception e) {
            log.warn("Gửi email đặt lại mật khẩu thất bại: {}", e.getMessage());
        }
    }
}
