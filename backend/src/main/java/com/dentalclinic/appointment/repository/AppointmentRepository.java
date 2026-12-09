package com.dentalclinic.appointment.repository;

import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.dentalclinic.appointment.entity.Appointment;
import com.dentalclinic.appointment.entity.AppointmentStatus;

public interface AppointmentRepository extends JpaRepository<Appointment, Integer> {

    List<Appointment> findByWorkSchedule_ScheduleIdAndStatusInOrderByAppointmentTime(Integer scheduleId,
            Collection<AppointmentStatus> statuses);

    long countByWorkSchedule_ScheduleId(Integer scheduleId);

    long countByWorkSchedule_ScheduleIdAndStatusNot(Integer scheduleId, AppointmentStatus status);

    // Giờ các lịch hẹn còn hiệu lực của một buổi làm việc (khung đã bị giữ chỗ)
    @Query("select l.appointmentTime from Appointment l where l.workSchedule.scheduleId = :scheduleId and l.status <> :cancelled")
    List<LocalTime> findBookedTimes(@Param("scheduleId") Integer scheduleId,
            @Param("cancelled") AppointmentStatus cancelled);

    // BR-23: số lịch hẹn còn hiệu lực của một người khám vào đúng ngày và giờ, với mọi bác sĩ
    @Query("""
            select count(l) from Appointment l
            where l.patient.patientId = :patientId and l.workSchedule.workDate = :date
              and l.appointmentTime = :time and l.status <> :cancelled""")
    long countActiveAt(@Param("patientId") Integer patientId, @Param("date") java.time.LocalDate date,
            @Param("time") LocalTime time, @Param("cancelled") AppointmentStatus cancelled);

    // Mọi lịch hẹn của các người khám thuộc một tài khoản, mới nhất trước; kèm sẵn người khám và bác sĩ
    @Query("""
            select l from Appointment l join fetch l.patient p join fetch l.workSchedule s join fetch s.doctor
            where p.account.accountId = :accountId
            order by s.workDate desc, l.appointmentTime desc""")
    List<Appointment> findByAccount(@Param("accountId") Integer accountId);

    @Query("""
            select l from Appointment l join fetch l.patient p join fetch l.workSchedule s join fetch s.doctor
            where l.appointmentId = :id""")
    java.util.Optional<Appointment> findDetailById(@Param("id") Integer id);

    // Lịch hẹn của một ngày cho màn tiếp nhận; kèm người khám, tài khoản (SĐT) và bác sĩ
    @Query("""
            select l from Appointment l join fetch l.patient p join fetch p.account
              join fetch l.workSchedule s join fetch s.doctor
            where s.workDate = :date and l.status <> :excluded
            order by l.appointmentTime, l.appointmentId""")
    List<Appointment> findByDate(@Param("date") java.time.LocalDate date, @Param("excluded") AppointmentStatus excluded);

    // Lịch chưa khám từ một ngày trở đi, để nhân viên lọc lịch bị ảnh hưởng (BR-15)
    @Query("""
            select l from Appointment l join fetch l.patient p join fetch p.account
              join fetch l.workSchedule s join fetch s.doctor d
            where s.workDate >= :fromDate and l.status in :statuses
            order by s.workDate, d.fullName, l.appointmentTime""")
    List<Appointment> findFrom(@Param("fromDate") java.time.LocalDate fromDate,
            @Param("statuses") Collection<AppointmentStatus> statuses);

    // BR-32: lịch ở trạng thái đã cho đến hết một ngày, trong các buổi ở trạng thái đã cho
    List<Appointment> findByStatusAndWorkSchedule_WorkDateLessThanEqualAndWorkSchedule_Status(
            AppointmentStatus status, java.time.LocalDate until,
            com.dentalclinic.schedule.entity.ScheduleStatus scheduleStatus);

    // Mỗi phần tử: [patientId, số lần, ngày khám gần nhất] của các lịch ở trạng thái đã cho
    @Query("""
            select l.patient.patientId, count(l), max(l.workSchedule.workDate) from Appointment l
            where l.patient.patientId in :patientIds and l.status = :status
            group by l.patient.patientId""")
    List<Object[]> summarizeByPatient(@Param("patientIds") Collection<Integer> patientIds,
            @Param("status") AppointmentStatus status);

    // Lịch chưa khám từ một ngày trở đi có dòng dịch vụ gắn với một trong các bước đã cho
    @Query("""
            select distinct l from Appointment l join fetch l.patient p join fetch p.account
              join fetch l.workSchedule s join fetch s.doctor
            where l.status in :statuses and s.workDate >= :fromDate
              and exists (select 1 from AppointmentDetail d where d.appointment = l and d.step.stepId in :stepIds)
            order by s.workDate, l.appointmentTime""")
    List<Appointment> findLinkedToSteps(@Param("stepIds") Collection<Integer> stepIds,
            @Param("statuses") Collection<AppointmentStatus> statuses, @Param("fromDate") java.time.LocalDate fromDate);

    // Lịch chưa khám của một người khám từ một ngày trở đi, sớm nhất trước
    @Query("""
            select l from Appointment l join fetch l.workSchedule s join fetch s.doctor
            where l.patient.patientId = :patientId and l.status in :statuses and s.workDate >= :fromDate
            order by s.workDate, l.appointmentTime""")
    List<Appointment> findUpcomingByPatient(@Param("patientId") Integer patientId,
            @Param("statuses") Collection<AppointmentStatus> statuses, @Param("fromDate") java.time.LocalDate fromDate);

    // Số lượt của một bác sĩ trong một ngày đang ở trạng thái đã cho
    long countByWorkSchedule_Doctor_DoctorIdAndWorkSchedule_WorkDateAndStatus(Integer doctorId,
            java.time.LocalDate date, AppointmentStatus status);

    // Người khám có lượt ở trạng thái đã cho với bác sĩ (theo tài khoản) hay không
    boolean existsByPatient_PatientIdAndWorkSchedule_Doctor_Account_AccountIdAndStatus(Integer patientId,
            Integer doctorAccountId, AppointmentStatus status);

    // Mỗi phần tử: [scheduleId, số lịch hẹn còn hiệu lực]
    @Query("""
            select l.workSchedule.scheduleId, count(l) from Appointment l
            where l.workSchedule.scheduleId in :scheduleIds and l.status <> :cancelled
            group by l.workSchedule.scheduleId""")
    List<Object[]> countActiveBySchedule(@Param("scheduleIds") Collection<Integer> scheduleIds,
            @Param("cancelled") AppointmentStatus cancelled);
}
