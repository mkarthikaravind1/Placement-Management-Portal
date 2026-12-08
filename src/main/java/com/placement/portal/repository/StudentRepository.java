package com.placement.portal.repository;

import com.placement.portal.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmail(String email);

    List<Student> findAllByOrderByNameAsc();

    boolean existsByEmail(String email);

    boolean existsByRollNumber(String rollNumber);

    // Single-column updates: they do not re-validate the whole row, so an older
    // row that predates a validation rule (e.g. the 10-digit phone) can still be updated.
    @Transactional
    @Modifying
    @Query("UPDATE Student s SET s.password = :password WHERE s.id = :id")
    void updatePassword(@Param("id") Long id, @Param("password") String password);

    // Academic details are controlled by the admin only
    @Transactional
    @Modifying
    @Query("UPDATE Student s SET s.cgpa = :cgpa, s.activeBacklogs = :backlogs, s.batchYear = :batchYear "
            + "WHERE s.id = :id")
    int updateAcademics(@Param("id") Long id, @Param("cgpa") Double cgpa,
            @Param("backlogs") Integer backlogs, @Param("batchYear") Integer batchYear);
}
