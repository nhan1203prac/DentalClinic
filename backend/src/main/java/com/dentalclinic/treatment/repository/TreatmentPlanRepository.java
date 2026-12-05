package com.dentalclinic.treatment.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.treatment.entity.TreatmentPlan;

public interface TreatmentPlanRepository extends JpaRepository<TreatmentPlan, Integer> {
    List<TreatmentPlan> findByPatient_PatientIdOrderByPlanId(Integer patientId);
}
