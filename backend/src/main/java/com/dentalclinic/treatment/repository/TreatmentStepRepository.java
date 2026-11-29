package com.dentalclinic.treatment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.treatment.entity.TreatmentStep;

public interface TreatmentStepRepository extends JpaRepository<TreatmentStep, Integer> {
}
