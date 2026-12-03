package com.example.chatapp.repository;

import com.example.chatapp.model.Admin;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AdminRepository extends JpaRepository<Admin, Long> {
    Optional<Admin> findByUsername(String username);
    boolean existsByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Admin a where a.passwordHash is null and a.password is not null order by a.id")
    List<Admin> lockLegacyAccounts();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Admin a where a.username = :username")
    Optional<Admin> lockForLogin(String username);
}
