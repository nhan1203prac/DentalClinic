package com.dentalclinic.appointment.job;

import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.dentalclinic.appointment.service.NoShowService;

// BR-32: 23:00 mỗi ngày chuyển lịch còn da_dat sang vang_mat.
// Tắt bằng app.appointment.no-show.enabled=false; đổi giờ chạy bằng app.appointment.no-show.cron.
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.appointment.no-show.enabled", havingValue = "true", matchIfMissing = true)
public class NoShowJob {
    private final NoShowService noShowService;
    private final Clock clock;

    @Scheduled(cron = "${app.appointment.no-show.cron:0 0 23 * * *}", zone = "Asia/Ho_Chi_Minh")
    public void runDaily() {
        run(LocalDate.now(clock));
    }

    // Bù cho những ngày backend tắt lúc 23:00; chưa đụng tới hôm nay vì người khám còn có thể đến
    @EventListener(ApplicationReadyEvent.class)
    public void runOnStartup() {
        run(LocalDate.now(clock).minusDays(1));
    }

    private void run(LocalDate until) {
        try {
            int count = noShowService.markNoShows(until);
            log.info("Đánh dấu vắng mặt đến hết ngày {}: {} lịch hẹn", until, count);
        } catch (RuntimeException e) {
            // Job lỗi không được làm sập ứng dụng; lần chạy sau quét lại cả các ngày trước
            log.error("Đánh dấu vắng mặt thất bại", e);
        }
    }
}
