package com.placement.portal.repository;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Student;
import com.placement.portal.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByStudent(Student student);

    List<Application> findByJob(Job job);

    Optional<Application> findByStudentAndJob(Student student, Job job);

    boolean existsByStudentAndJob(Student student, Job job);

    long countByStudent(Student student);

    long countByStudentAndStatus(Student student, Application.Status status);
}