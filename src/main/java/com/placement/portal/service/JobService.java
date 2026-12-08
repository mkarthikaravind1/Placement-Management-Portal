package com.placement.portal.service;

import com.placement.portal.entity.Job;
import com.placement.portal.repository.ApplicationRepository;
import com.placement.portal.repository.JobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;

    public JobService(JobRepository jobRepository, ApplicationRepository applicationRepository) {
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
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

    // Delete a job together with its applications.
    // Returns false if the job does not exist.
    @Transactional
    public boolean deleteById(Long id) {
        if (!jobRepository.existsById(id)) {
            return false;
        }
        applicationRepository.deleteByJobId(id);
        jobRepository.deleteById(id);
        return true;
    }

    // Total count (admin dashboard) - a COUNT query instead of loading every row
    public long count() {
        return jobRepository.count();
    }
}
