package com.dentalclinic.patient.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.patient.entity.Patient;

public interface PatientRepository extends JpaRepository<Patient, Integer> {
    List<Patient> findByAccount_AccountIdOrderByPatientId(Integer accountId);

    // BR-03: không trùng bộ (tài khoản, họ tên, ngày sinh)
    boolean existsByAccount_AccountIdAndFullNameAndDateOfBirth(Integer accountId, String fullName, LocalDate dateOfBirth);
}
