package com.dentalclinic.appointment.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.dentalclinic.appointment.entity.AppointmentDetail;
import com.dentalclinic.appointment.entity.DetailStatus;

public interface AppointmentDetailRepository extends JpaRepository<AppointmentDetail, Integer> {

    long countByAppointment_AppointmentIdAndStatus(Integer appointmentId, DetailStatus status);

    // BR-41: bước còn được dòng nào khác ghi nhận đã thực hiện hay không
    boolean existsByStep_StepIdAndStatusAndDetailIdNot(Integer stepId, DetailStatus status, Integer detailId);

    // Chi tiết dịch vụ của nhiều lịch hẹn, kèm dịch vụ để lấy tên
    @Query("select c from AppointmentDetail c join fetch c.dentalService where c.appointment.appointmentId in :ids order by c.detailId")
    List<AppointmentDetail> findWithServiceByAppointments(@Param("ids") Collection<Integer> appointmentIds);
}
