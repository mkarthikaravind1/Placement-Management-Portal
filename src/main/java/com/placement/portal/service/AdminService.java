package com.placement.portal.service;

import com.placement.portal.entity.Admin;
import com.placement.portal.repository.AdminRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

// Admin login itself is handled by Spring Security (see security/SecurityConfig).
@Service
public class AdminService {

    private final AdminRepository adminRepository;

    public AdminService(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    // Get admin by ID
    public Optional<Admin> findById(Long id) {
        return adminRepository.findById(id);
    }
}
