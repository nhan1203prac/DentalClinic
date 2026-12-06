package com.dentalclinic.examination.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.dentalclinic.appointment.entity.AppointmentStatus;
import com.dentalclinic.examination.entity.ExamRecord;

public interface ExamRecordRepository extends JpaRepository<ExamRecord, Integer> {
    // BR-30: số hồ sơ khám đã có của một buổi làm việc
    long countByAppointment_WorkSchedule_ScheduleId(Integer scheduleId);

    List<ExamRecord> findByAppointment_AppointmentIdIn(Collection<Integer> appointmentIds);

    Optional<ExamRecord> findByAppointment_AppointmentId(Integer appointmentId);

    // Các lần khám của một người ở trạng thái đã cho, lần mới nhất trước
    @Query("""
            select r from ExamRecord r join fetch r.appointment a join fetch a.workSchedule s join fetch s.doctor
            where a.patient.patientId = :patientId and a.status = :status
            order by s.workDate desc, a.appointmentTime desc, r.examRecordId desc""")
    List<ExamRecord> findByPatientAndStatus(@Param("patientId") Integer patientId,
            @Param("status") AppointmentStatus status);

    // Hàng chờ của một bác sĩ trong ngày: các lượt đã tiếp nhận, theo số thứ tự
    @Query("""
            select r from ExamRecord r join fetch r.appointment l join fetch l.patient
              join fetch l.workSchedule s
            where s.doctor.doctorId = :doctorId and s.workDate = :date and l.status in :statuses
            order by r.queueNumber""")
    List<ExamRecord> findQueue(@Param("doctorId") Integer doctorId, @Param("date") LocalDate date,
            @Param("statuses") Collection<AppointmentStatus> statuses);
}
