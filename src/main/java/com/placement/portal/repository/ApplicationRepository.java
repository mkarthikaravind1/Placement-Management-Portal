package com.placement.portal.repository;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    @Query("SELECT a FROM Application a JOIN FETCH a.job j JOIN FETCH j.company WHERE a.student = :student")
    List<Application> findByStudentWithDetails(@Param("student") Student student);

    boolean existsByStudentAndJob(Student student, Job job);

    long countByStudent(Student student);

    long countByStudentAndStatus(Student student, Application.Status status);

    // Used when deleting a job or a company, so the foreign keys never block the delete
    @Modifying
    @Query("DELETE FROM Application a WHERE a.job.id = :jobId")
    void deleteByJobId(@Param("jobId") Long jobId);

    @Modifying
    @Query("DELETE FROM Application a WHERE a.job.id IN (SELECT j.id FROM Job j WHERE j.company.id = :companyId)")
    void deleteByCompanyId(@Param("companyId") Long companyId);
}
