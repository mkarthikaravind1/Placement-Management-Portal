package com.placement.portal.service;

import com.placement.portal.entity.Admin;
import com.placement.portal.repository.AdminRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AdminService {

    private final AdminRepository adminRepository;

    public AdminService(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    // Login - returns the admin if credentials match, empty otherwise
    public Optional<Admin> login(String email, String password) {
        Optional<Admin> adminOpt = adminRepository.findByEmail(email);
        if (adminOpt.isPresent()) {
            Admin admin = adminOpt.get();
            if (admin.getPassword().equals(password)) {
                return Optional.of(admin);
            }
        }
        return Optional.empty();
    }

    // Get admin by ID
    public Optional<Admin> findById(Long id) {
        return adminRepository.findById(id);
    }
}