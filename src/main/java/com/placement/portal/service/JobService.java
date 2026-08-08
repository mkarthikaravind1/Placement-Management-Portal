package com.placement.portal.service;

import com.placement.portal.entity.Job;
import com.placement.portal.repository.JobRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class JobService {

    private final JobRepository jobRepository;

    public JobService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    // Get all jobs (for admin view)
    public List<Job> findAll() {
        return jobRepository.findAllByOrderByDeadlineAsc();
    }

    // Get only active jobs (deadline is today or in the future) for students
    public List<Job> findActiveJobs() {
        return jobRepository.findByDeadlineGreaterThanEqual(LocalDate.now());
    }

    // Get job by ID
    public Optional<Job> findById(Long id) {
        return jobRepository.findById(id);
    }

    // Save a new job or update an existing one
    public void save(Job job) {
        jobRepository.save(job);
    }

    // Delete a job by ID
    public void deleteById(Long id) {
        jobRepository.deleteById(id);
    }
}