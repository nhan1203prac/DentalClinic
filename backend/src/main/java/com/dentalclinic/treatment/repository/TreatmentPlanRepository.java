package com.dentalclinic.treatment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.treatment.entity.TreatmentPlan;

public interface TreatmentPlanRepository extends JpaRepository<TreatmentPlan, Integer> {
}
