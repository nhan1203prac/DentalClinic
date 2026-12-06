package com.dentalclinic.notification.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.dentalclinic.notification.entity.Notification;
import com.dentalclinic.notification.entity.NotificationType;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    boolean existsByStep_StepIdAndNotificationTypeAndSentAtGreaterThanEqual(Integer stepId,
            NotificationType notificationType, LocalDateTime since);

    // BR-51: người nhận suy ra qua lịch hẹn (hủy lịch) hoặc qua bước và lộ trình (nhắc tái khám), tới người khám
    String OF_PATIENTS = "(a.patient.patientId in :patientIds or t.patient.patientId in :patientIds)";

    @Query("select n from Notification n left join n.appointment a left join n.step s left join s.treatmentPlan t where "
            + OF_PATIENTS + " order by n.sentAt desc, n.notificationId desc")
    List<Notification> findOfPatients(@Param("patientIds") Collection<Integer> patientIds, Pageable pageable);

    @Query("select n from Notification n left join n.appointment a left join n.step s left join s.treatmentPlan t where "
            + OF_PATIENTS + " and n.read = false")
    List<Notification> findUnreadOfPatients(@Param("patientIds") Collection<Integer> patientIds);

    @Query("select count(n) from Notification n left join n.appointment a left join n.step s left join s.treatmentPlan t where "
            + OF_PATIENTS + " and n.read = false")
    long countUnreadOfPatients(@Param("patientIds") Collection<Integer> patientIds);
}
