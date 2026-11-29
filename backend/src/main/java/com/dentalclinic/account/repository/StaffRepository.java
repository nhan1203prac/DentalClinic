package com.dentalclinic.account.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.account.entity.Staff;

public interface StaffRepository extends JpaRepository<Staff, Integer> {
    Optional<Staff> findByAccount_AccountId(Integer accountId);
}
