package com.dentalclinic.treatment.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.dentalclinic.treatment.entity.PlanStatus;
import com.dentalclinic.treatment.entity.StepStatus;
import com.dentalclinic.treatment.entity.TreatmentStep;

public interface TreatmentStepRepository extends JpaRepository<TreatmentStep, Integer> {
    List<TreatmentStep> findByTreatmentPlan_PlanIdInOrderByStepOrder(Collection<Integer> planIds);

    // BR-44: khóa dòng bước để hai lần đặt cùng lúc chạy lần lượt
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TreatmentStep> findWithLockByStepId(Integer stepId);

    // BR-44: bước đang chờ thực hiện của mọi người khám thuộc một tài khoản
    @Query("""
            select s from TreatmentStep s join fetch s.treatmentPlan t join fetch t.patient p
            where p.account.accountId = :accountId and s.status = :stepStatus and t.status = :planStatus
            order by s.plannedDate, s.stepId""")
    List<TreatmentStep> findPendingByAccount(@Param("accountId") Integer accountId,
            @Param("stepStatus") StepStatus stepStatus, @Param("planStatus") PlanStatus planStatus);

    // BR-43: bước ở trạng thái đã cho, thuộc lộ trình ở trạng thái đã cho, ngày dự kiến trong khoảng
    @Query("""
            select s from TreatmentStep s join fetch s.treatmentPlan t join fetch t.patient
            where s.status = :stepStatus and t.status = :planStatus
              and s.plannedDate between :fromDate and :toDate
            order by s.plannedDate, s.stepId""")
    List<TreatmentStep> findDue(@Param("stepStatus") StepStatus stepStatus, @Param("planStatus") PlanStatus planStatus,
            @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);
}
