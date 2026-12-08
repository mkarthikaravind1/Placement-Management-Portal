package com.placement.portal.repository;

import com.placement.portal.entity.Recruiter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface RecruiterRepository extends JpaRepository<Recruiter, Long> {

    Optional<Recruiter> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Recruiter> findByCompanyIdOrderByNameAsc(Long companyId);

    @Transactional
    @Modifying
    @Query("UPDATE Recruiter r SET r.password = :password WHERE r.id = :id")
    int updatePassword(@Param("id") Long id, @Param("password") String password);
}
