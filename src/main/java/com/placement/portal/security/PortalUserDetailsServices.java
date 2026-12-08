package com.placement.portal.security;

import com.placement.portal.repository.AdminRepository;
import com.placement.portal.repository.RecruiterRepository;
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
    private final RecruiterRepository recruiterRepository;

    public PortalUserDetailsServices(StudentRepository studentRepository, AdminRepository adminRepository,
            RecruiterRepository recruiterRepository) {
        this.studentRepository = studentRepository;
        this.adminRepository = adminRepository;
        this.recruiterRepository = recruiterRepository;
    }

    public UserDetailsService recruiters() {
        return email -> recruiterRepository.findByEmail(email.trim())
                .map(r -> new PortalUser(r.getId(), r.getEmail(), r.getName(), r.getPassword(),
                        PortalUser.Role.RECRUITER, r.getCompany().getId(), r.isActive()))
                .orElseThrow(() -> new UsernameNotFoundException("No recruiter with that email"));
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
