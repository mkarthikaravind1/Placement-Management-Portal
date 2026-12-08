package com.placement.portal.service;

import com.placement.portal.entity.Company;
import com.placement.portal.repository.ApplicationRepository;
import com.placement.portal.repository.ApplicationStatusHistoryRepository;
import com.placement.portal.repository.CompanyRepository;
import com.placement.portal.repository.JobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;

    public CompanyService(CompanyRepository companyRepository,
            JobRepository jobRepository,
            ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository) {
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
    }

    // Get all companies sorted by name
    public List<Company> findAll() {
        return companyRepository.findAllByOrderByNameAsc();
    }

    // Get company by ID
    public Optional<Company> findById(Long id) {
        return companyRepository.findById(id);
    }

    // Save a new company or update an existing one
    public void save(Company company) {
        companyRepository.save(company);
    }

    // Delete a company with all of its jobs and their applications, in one transaction.
    // (Deleting child rows first means the foreign keys never block the delete,
    // even on a database whose foreign keys were created without ON DELETE CASCADE.)
    // Returns false if the company does not exist.
    @Transactional
    public boolean deleteById(Long id) {
        if (!companyRepository.existsById(id)) {
            return false;
        }
        historyRepository.deleteByCompanyId(id);
        applicationRepository.deleteByCompanyId(id);
        // entity deletes (not a bulk query) so each job's department rows are removed too
        jobRepository.deleteAll(jobRepository.findByCompanyId(id));
        companyRepository.deleteById(id);
        return true;
    }

    // Total count (admin dashboard) - a COUNT query instead of loading every row
    public long count() {
        return companyRepository.count();
    }
}
