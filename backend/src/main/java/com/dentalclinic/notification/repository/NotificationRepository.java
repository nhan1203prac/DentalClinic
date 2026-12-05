package com.dentalclinic.notification.repository;

import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    boolean existsByStep_StepIdAndNotificationTypeAndSentAtGreaterThanEqual(Integer stepId,
            NotificationType notificationType, LocalDateTime since);
}
