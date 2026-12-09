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

    // BR-43: bước đã có lịch từ một ngày trở đi ở một trong các trạng thái đã cho
    boolean existsByStep_StepIdAndAppointment_StatusInAndAppointment_WorkSchedule_WorkDateGreaterThanEqual(
            Integer stepId, Collection<com.dentalclinic.appointment.entity.AppointmentStatus> statuses,
            java.time.LocalDate fromDate);

    // Chỉ các dòng gắn bước, kèm bước và lộ trình để biết bước hoặc lộ trình còn hiệu lực không
    @Query("select c from AppointmentDetail c join fetch c.step s join fetch s.treatmentPlan where c.appointment.appointmentId in :ids")
    List<AppointmentDetail> findWithStepByAppointments(@Param("ids") Collection<Integer> appointmentIds);

    // Chi tiết dịch vụ của nhiều lịch hẹn, kèm dịch vụ để lấy tên
    @Query("select c from AppointmentDetail c join fetch c.dentalService where c.appointment.appointmentId in :ids order by c.detailId")
    List<AppointmentDetail> findWithServiceByAppointments(@Param("ids") Collection<Integer> appointmentIds);
}
