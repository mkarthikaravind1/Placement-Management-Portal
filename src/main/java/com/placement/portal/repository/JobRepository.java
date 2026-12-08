package com.placement.portal.repository;

import com.placement.portal.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findAllByOrderByDeadlineAsc();

    List<Job> findByDeadlineGreaterThanEqual(LocalDate date);

    @Modifying
    @Query("DELETE FROM Job j WHERE j.company.id = :companyId")
    void deleteByCompanyId(@Param("companyId") Long companyId);
}
