package com.dentalclinic.patient.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.patient.entity.MedicalHistory;

public interface MedicalHistoryRepository extends JpaRepository<MedicalHistory, Integer> {
    List<MedicalHistory> findByPatient_PatientIdInOrderByHistoryId(Collection<Integer> patientIds);
}
