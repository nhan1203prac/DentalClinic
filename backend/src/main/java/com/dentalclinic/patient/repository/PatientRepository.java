package com.dentalclinic.patient.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.dentalclinic.patient.entity.Patient;

public interface PatientRepository extends JpaRepository<Patient, Integer> {
    List<Patient> findByAccount_AccountIdOrderByPatientId(Integer accountId);

    // Tra cứu theo tên người khám hoặc số điện thoại của tài khoản; keyword đã escape % và _ (escape bằng \)
    @Query(value = """
            select p from Patient p join p.account a
            where lower(p.fullName) like lower(concat('%', :keyword, '%')) escape '\\'
               or a.phone like concat('%', :keyword, '%') escape '\\'""",
            countQuery = """
            select count(p) from Patient p join p.account a
            where lower(p.fullName) like lower(concat('%', :keyword, '%')) escape '\\'
               or a.phone like concat('%', :keyword, '%') escape '\\'""")
    Page<Patient> search(@Param("keyword") String keyword, Pageable pageable);

    // BR-03: không trùng bộ (tài khoản, họ tên, ngày sinh)
    boolean existsByAccount_AccountIdAndFullNameAndDateOfBirth(Integer accountId, String fullName, LocalDate dateOfBirth);
}
