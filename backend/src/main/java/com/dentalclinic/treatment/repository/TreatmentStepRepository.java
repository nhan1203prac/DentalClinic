package com.dentalclinic.treatment.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.treatment.entity.TreatmentStep;

public interface TreatmentStepRepository extends JpaRepository<TreatmentStep, Integer> {
    List<TreatmentStep> findByTreatmentPlan_PlanIdInOrderByStepOrder(Collection<Integer> planIds);
}
