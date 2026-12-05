package com.dentalclinic.treatment.job;

import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.dentalclinic.treatment.service.ReminderService;

// BR-43: 07:00 mỗi ngày nhắc tái khám; chạy thêm khi khởi động để bù lúc backend tắt.
// Tắt bằng app.treatment.reminder.enabled=false; đổi giờ chạy bằng app.treatment.reminder.cron.
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.treatment.reminder.enabled", havingValue = "true", matchIfMissing = true)
public class ReminderJob {
    private final ReminderService reminderService;
    private final Clock clock;

    @Scheduled(cron = "${app.treatment.reminder.cron:0 0 7 * * *}", zone = "Asia/Ho_Chi_Minh")
    @EventListener(ApplicationReadyEvent.class)
    public void run() {
        LocalDate today = LocalDate.now(clock);
        try {
            int count = reminderService.sendReminders(today);
            log.info("Nhắc tái khám ngày {}: tạo {} thông báo", today, count);
        } catch (RuntimeException e) {
            // Job lỗi không được làm sập ứng dụng; lần chạy sau nhắc bù
            log.error("Nhắc tái khám thất bại", e);
        }
    }
}
