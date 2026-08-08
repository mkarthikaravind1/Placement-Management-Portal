package com.placement.portal.service;

import com.placement.portal.entity.Company;
import com.placement.portal.repository.CompanyRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CompanyService {

    private final CompanyRepository companyRepository;

    public CompanyService(CompanyRepository companyRepository) {
        this.companyRepository = companyRepository;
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

    // Delete a company by ID
    public void deleteById(Long id) {
        companyRepository.deleteById(id);
    }
}