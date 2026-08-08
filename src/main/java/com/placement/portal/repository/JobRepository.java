package com.placement.portal.repository;

import com.placement.portal.entity.Job;
import com.placement.portal.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findAllByOrderByDeadlineAsc();

    List<Job> findByCompany(Company company);

    List<Job> findByDeadlineGreaterThanEqual(LocalDate date);
}