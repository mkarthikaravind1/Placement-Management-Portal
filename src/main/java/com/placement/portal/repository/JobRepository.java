package com.placement.portal.repository;

import com.placement.portal.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findAllByOrderByDeadlineAsc();

    List<Job> findByDeadlineGreaterThanEqualOrderByDeadlineAsc(LocalDate date);

    List<Job> findByCompanyId(Long companyId);

    // Jobs whose deadline falls in [from, to] - the deadline reminder job
    List<Job> findByDeadlineBetweenOrderByDeadlineAsc(java.time.LocalDate from, java.time.LocalDate to);
}
