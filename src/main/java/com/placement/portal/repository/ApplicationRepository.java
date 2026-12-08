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

    @Query("SELECT a FROM Application a JOIN FETCH a.job j JOIN FETCH j.company "
            + "WHERE a.student = :student ORDER BY a.applicationDate DESC, a.id DESC")
    List<Application> findByStudentWithDetails(@Param("student") Student student);

    // One query for the admin list instead of one extra query per row (N+1)
    @Query("SELECT a FROM Application a JOIN FETCH a.student JOIN FETCH a.job j JOIN FETCH j.company "
            + "ORDER BY a.applicationDate DESC, a.id DESC")
    List<Application> findAllWithDetails();

    @Query("SELECT a FROM Application a JOIN FETCH a.student JOIN FETCH a.job j JOIN FETCH j.company "
            + "WHERE j.id = :jobId ORDER BY a.applicationDate, a.id")
    List<Application> findByJobIdWithDetails(@Param("jobId") Long jobId);

    @Query("SELECT a FROM Application a JOIN FETCH a.job j JOIN FETCH j.company "
            + "WHERE a.student = :student AND a.status = :status")
    List<Application> findByStudentAndStatus(@Param("student") Student student,
            @Param("status") Application.Status status);

    boolean existsByStudentAndJob(Student student, Job job);

    // Students with at least one offer (for the "placed" filter and the student export)
    @Query("SELECT DISTINCT a.student.id FROM Application a WHERE a.status = :status")
    List<Long> findStudentIdsWithStatus(@Param("status") Application.Status status);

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
