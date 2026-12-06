package com.dentalclinic.examination.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.dentalclinic.examination.entity.ToothRecord;

public interface ToothRecordRepository extends JpaRepository<ToothRecord, Integer> {
    List<ToothRecord> findByExamRecord_ExamRecordIdOrderByToothNumber(Integer examRecordId);

    List<ToothRecord> findByExamRecord_ExamRecordIdInOrderByToothNumber(Collection<Integer> examRecordIds);

    // Sơ đồ của các lần khám trước thời điểm (date, time) của người này, lần gần nhất đứng đầu
    @Query("""
            select t from ToothRecord t
            join fetch t.examRecord r
            join fetch r.appointment a
            join fetch a.workSchedule w
            where a.patient.patientId = :patientId
              and (w.workDate < :date or (w.workDate = :date and a.appointmentTime < :time))
            order by w.workDate desc, a.appointmentTime desc, r.examRecordId desc
            """)
    List<ToothRecord> findEarlier(@Param("patientId") Integer patientId, @Param("date") LocalDate date,
            @Param("time") LocalTime time);
}
