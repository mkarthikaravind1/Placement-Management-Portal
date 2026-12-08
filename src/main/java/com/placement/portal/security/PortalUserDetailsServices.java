package com.placement.portal.security;

import com.placement.portal.repository.AdminRepository;
import com.placement.portal.repository.StudentRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

// Looks up login accounts. Each role has its own table and its own login page,
// so each gets its own UserDetailsService.
@Component
public class PortalUserDetailsServices {

    private final StudentRepository studentRepository;
    private final AdminRepository adminRepository;

    public PortalUserDetailsServices(StudentRepository studentRepository, AdminRepository adminRepository) {
        this.studentRepository = studentRepository;
        this.adminRepository = adminRepository;
    }

    public UserDetailsService students() {
        return email -> studentRepository.findByEmail(email.trim())
                .map(s -> new PortalUser(s.getId(), s.getEmail(), s.getName(), s.getPassword(),
                        PortalUser.Role.STUDENT))
                .orElseThrow(() -> new UsernameNotFoundException("No student with that email"));
    }

    public UserDetailsService admins() {
        return email -> adminRepository.findByEmail(email.trim())
                .map(a -> new PortalUser(a.getId(), a.getEmail(), a.getName(), a.getPassword(),
                        PortalUser.Role.ADMIN))
                .orElseThrow(() -> new UsernameNotFoundException("No admin with that email"));
    }
}
