package com.dentalclinic.schedule.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import com.dentalclinic.schedule.entity.WorkSchedule;

public interface WorkScheduleRepository extends JpaRepository<WorkSchedule, Integer> {

    @Query("""
            select l from WorkSchedule l
            where l.workDate between :from and :to and (:doctorId is null or l.doctor.doctorId = :doctorId)
            order by l.workDate, l.doctor.doctorId""")
    List<WorkSchedule> findInRange(@Param("from") LocalDate from, @Param("to") LocalDate to,
            @Param("doctorId") Integer doctorId);

    Optional<WorkSchedule> findByDoctor_DoctorIdAndWorkDate(Integer doctorId, LocalDate date);

    // Buổi làm việc của các bác sĩ đang làm trong một ngày, kèm bác sĩ để khỏi truy vấn lẻ
    @Query("""
            select l from WorkSchedule l join fetch l.doctor b
            where l.workDate = :date and b.employmentStatus = com.dentalclinic.account.entity.EmploymentStatus.dang_lam
              and (:doctorId is null or b.doctorId = :doctorId)
            order by b.fullName""")
    List<WorkSchedule> findWorkingOn(@Param("date") LocalDate date, @Param("doctorId") Integer doctorId);

    // Khóa buổi khi đổi lịch để không đụng với tiếp nhận hoặc bắt đầu khám đang diễn ra
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<WorkSchedule> findWithLockByScheduleId(Integer scheduleId);

    // Khóa buổi làm việc của một lịch hẹn (SELECT ... FOR UPDATE) để cấp số thứ tự lần lượt (BR-30)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select s from WorkSchedule s
            where s.scheduleId = (select l.workSchedule.scheduleId from Appointment l where l.appointmentId = :appointmentId)""")
    Optional<WorkSchedule> lockByAppointment(@Param("appointmentId") Integer appointmentId);
}
