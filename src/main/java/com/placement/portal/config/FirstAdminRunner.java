package com.placement.portal.config;

import com.placement.portal.entity.Admin;
import com.placement.portal.repository.AdminRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Creates the first admin account on a server without sample data, so someone can log in.
// Runs only when the admins table is empty and both portal.first-admin.email and
// portal.first-admin.password are set (PORTAL_FIRST_ADMIN_EMAIL / PORTAL_FIRST_ADMIN_PASSWORD
// in Docker). Once any admin exists it does nothing, so the settings can then be removed.
@Component
public class FirstAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdminRunner.class);

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String name;

    public FirstAdminRunner(AdminRepository adminRepository, PasswordEncoder passwordEncoder,
            @Value("${portal.first-admin.email:}") String email,
            @Value("${portal.first-admin.password:}") String password,
            @Value("${portal.first-admin.name:Placement Officer}") String name) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email == null ? "" : email.trim();
        this.password = password == null ? "" : password;
        this.name = name == null || name.isBlank() ? "Placement Officer" : name.trim();
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminRepository.count() > 0) {
            return;
        }
        if (email.isEmpty() || password.isEmpty()) {
            log.warn("There is no admin account. Set portal.first-admin.email and portal.first-admin.password "
                    + "(PORTAL_FIRST_ADMIN_EMAIL / PORTAL_FIRST_ADMIN_PASSWORD) to create one at startup.");
            return;
        }
        if (password.length() < 8) {
            log.error("portal.first-admin.password must be at least 8 characters; no admin was created.");
            return;
        }
        adminRepository.save(new Admin(name, email, passwordEncoder.encode(password)));
        log.info("Created the first admin account {}", email);
    }
}
