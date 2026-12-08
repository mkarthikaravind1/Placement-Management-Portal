package com.placement.portal.repository;

import com.placement.portal.entity.LoginAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

    Optional<LoginAttempt> findByAccountTypeAndEmail(String accountType, String email);

    @Modifying
    @Query("DELETE FROM LoginAttempt a WHERE a.accountType = :accountType AND a.email = :email")
    int deleteByAccountTypeAndEmail(@Param("accountType") String accountType, @Param("email") String email);

    // Rows whose window and lock are both over
    @Modifying
    @Query("DELETE FROM LoginAttempt a WHERE a.windowStart < :before AND (a.lockedUntil IS NULL OR a.lockedUntil < :now)")
    int deleteStale(@Param("before") LocalDateTime before, @Param("now") LocalDateTime now);
}
