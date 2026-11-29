package com.dentalclinic.account.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.account.entity.Account;

public interface AccountRepository extends JpaRepository<Account, Integer> {
    Optional<Account> findByUsername(String username);

    boolean existsByUsername(String username);
}
