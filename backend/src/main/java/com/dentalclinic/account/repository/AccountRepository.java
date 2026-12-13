package com.dentalclinic.account.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dentalclinic.account.entity.Account;

public interface AccountRepository extends JpaRepository<Account, Integer> {
    Optional<Account> findByUsername(String username);

    boolean existsByUsername(String username);

    // Cột so sánh không phân biệt hoa thường (collation của CSDL)
    boolean existsByEmail(String email);

    Optional<Account> findByEmail(String email);

    boolean existsByEmailAndAccountIdNot(String email, Integer accountId);
}
