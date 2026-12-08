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
        STUDENT, ADMIN
    }

    private final Long id;
    private final String email;
    private final String name;
    private final String passwordHash;
    private final Role role;

    public PortalUser(Long id, String email, String name, String passwordHash, Role role) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.passwordHash = passwordHash;
        this.role = role;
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
