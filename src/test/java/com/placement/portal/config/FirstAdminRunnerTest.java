package com.placement.portal.config;

import com.placement.portal.entity.Admin;
import com.placement.portal.repository.AdminRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// The first admin is created only on an empty admins table, with a hashed password
class FirstAdminRunnerTest {

    private final AdminRepository repository = mock(AdminRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private FirstAdminRunner runner(String email, String password) {
        return new FirstAdminRunner(repository, encoder, email, password, "Officer");
    }

    @Test
    void createsTheFirstAdminWithAHashedPassword() {
        when(repository.count()).thenReturn(0L);
        runner(" boss@college.test ", "long-secret-1").run(null);
        ArgumentCaptor<Admin> saved = ArgumentCaptor.forClass(Admin.class);
        verify(repository).save(saved.capture());
        assertEquals("boss@college.test", saved.getValue().getEmail());
        assertTrue(encoder.matches("long-secret-1", saved.getValue().getPassword()));
    }

    @Test
    void doesNothingOnceAnAdminExists() {
        when(repository.count()).thenReturn(1L);
        runner("boss@college.test", "long-secret-1").run(null);
        verify(repository, never()).save(any());
    }

    @Test
    void doesNothingWithoutSettingsOrWithAShortPassword() {
        when(repository.count()).thenReturn(0L);
        runner("", "").run(null);
        runner("boss@college.test", "short").run(null);
        verify(repository, never()).save(any());
    }
}
