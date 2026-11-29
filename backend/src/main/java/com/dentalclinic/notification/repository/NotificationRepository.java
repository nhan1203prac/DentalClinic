package com.dentalclinic.notification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.notification.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {
}
