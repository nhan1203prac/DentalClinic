package com.dentalclinic.account.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.account.entity.Doctor;
import com.dentalclinic.account.entity.EmploymentStatus;

public interface DoctorRepository extends JpaRepository<Doctor, Integer> {
    List<Doctor> findByEmploymentStatus(EmploymentStatus employmentStatus);

    Optional<Doctor> findByAccount_AccountId(Integer accountId);

    Optional<Doctor> findByDoctorIdAndEmploymentStatus(Integer doctorId, EmploymentStatus employmentStatus);
}
