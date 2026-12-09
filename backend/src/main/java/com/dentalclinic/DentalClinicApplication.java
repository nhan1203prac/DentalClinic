package com.dentalclinic;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

// Bật @Scheduled cho các job định kỳ (sao chép lịch tuần, nhắc tái khám, đánh dấu vắng mặt)
// và @Async để gửi email không làm chậm hay làm hỏng việc tạo thông báo
@EnableScheduling
@EnableAsync
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class DentalClinicApplication {
    public static void main(String[] args) {
        SpringApplication.run(DentalClinicApplication.class, args);
    }
}
