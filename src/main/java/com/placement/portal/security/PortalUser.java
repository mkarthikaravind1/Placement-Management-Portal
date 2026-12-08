package com.placement.portal.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

// The logged-in user, kept in the security context. Controllers receive it with
// @AuthenticationPrincipal PortalUser user, so they no longer read ids from the session.
public class PortalUser implements UserDetails, Serializable {

    public enum Role {
        STUDENT, ADMIN, RECRUITER
    }

    private final Long id;
    private final String email;
    private final String name;
    private final String passwordHash;
    private final Role role;
    private final Long companyId; // recruiters only: the company they hire for
    private final boolean enabled;

    public PortalUser(Long id, String email, String name, String passwordHash, Role role) {
        this(id, email, name, passwordHash, role, null, true);
    }

    public PortalUser(Long id, String email, String name, String passwordHash, Role role,
            Long companyId, boolean enabled) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.passwordHash = passwordHash;
        this.role = role;
        this.companyId = companyId;
        this.enabled = enabled;
    }

    public Long getCompanyId() {
        return companyId;
    }

    // A switched-off recruiter account cannot log in (Spring Security checks this)
    @Override
    public boolean isEnabled() {
        return enabled;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public Role getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
