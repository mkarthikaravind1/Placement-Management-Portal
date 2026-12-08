package com.placement.portal.repository;

import com.placement.portal.entity.PasswordResetCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetCodeRepository extends JpaRepository<PasswordResetCode, Long> {

    Optional<PasswordResetCode> findTopByEmailAndAccountTypeOrderByCreatedAtDesc(
            String email, PasswordResetCode.AccountType accountType);

    @Transactional
    @Modifying
    @Query("DELETE FROM PasswordResetCode c WHERE c.email = :email AND c.accountType = :type")
    void deleteAllFor(@Param("email") String email, @Param("type") PasswordResetCode.AccountType type);

    @Transactional
    @Modifying
    @Query("DELETE FROM PasswordResetCode c WHERE c.expiresAt < :before")
    int deleteExpired(@Param("before") LocalDateTime before);
}
