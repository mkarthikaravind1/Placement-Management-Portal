package com.placement.portal.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

// Spring Security setup.
//  - Two independent logins (admin and student), each with its own login page,
//    account table and security-context key in the session, so a student and an
//    admin can be logged in in the same browser and logging out of one keeps the other.
//  - Passwords are checked with BCrypt (PasswordEncoder bean in config/PasswordConfig).
//  - CSRF protection is on: Thymeleaf adds the hidden token to every th:action form.
//  - Students get an optional "Remember me" cookie.
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // The default UserDetailsService (students). Declaring it as a bean also stops
    // Spring Boot from creating its own in-memory "user" account.
    @Bean
    public UserDetailsService studentUserDetailsService(PortalUserDetailsServices services) {
        return services.students();
    }

    // --- Admin area: /admin/** ---
    @Bean
    @Order(1)
    public SecurityFilterChain adminChain(HttpSecurity http, PortalUserDetailsServices services,
            PasswordEncoder encoder) throws Exception {
        http.securityMatcher("/admin/**")
                .authenticationManager(manager(services.admins(), encoder))
                .securityContext(c -> c.securityContextRepository(contextRepository("ADMIN")))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin/login").permitAll()
                        .anyRequest().hasRole("ADMIN"))
                .formLogin(form -> form
                        .loginPage("/admin/login")
                        .loginProcessingUrl("/admin/login")
                        .usernameParameter("email")
                        .defaultSuccessUrl("/admin/dashboard", true)
                        .failureUrl("/admin/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/admin/logout")
                        .logoutSuccessUrl("/?logout")
                        .invalidateHttpSession(false)); // keep a student login in the same browser
        return http.build();
    }

    // --- Everything else: home page, student area ---
    @Bean
    @Order(2)
    public SecurityFilterChain studentChain(HttpSecurity http, PortalUserDetailsServices services,
            PasswordEncoder encoder,
            @Value("${portal.remember-me.key:change-this-remember-me-key}") String rememberMeKey)
            throws Exception {
        UserDetailsService students = services.students();
        http.authenticationManager(manager(students, encoder))
                .securityContext(c -> c.securityContextRepository(contextRepository("STUDENT")))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/student/login", "/student/register").permitAll()
                        .requestMatchers("/student/**").hasRole("STUDENT")
                        .anyRequest().permitAll())
                .formLogin(form -> form
                        .loginPage("/student/login")
                        .loginProcessingUrl("/student/login")
                        .usernameParameter("email")
                        .defaultSuccessUrl("/student/dashboard", true)
                        .failureUrl("/student/login?error")
                        .permitAll())
                .rememberMe(remember -> remember
                        .key(rememberMeKey)
                        .rememberMeCookieName("remember-student")
                        .tokenValiditySeconds(14 * 24 * 60 * 60)
                        .userDetailsService(students))
                .logout(logout -> logout
                        .logoutUrl("/student/logout")
                        .logoutSuccessUrl("/?logout")
                        .deleteCookies("remember-student")
                        .invalidateHttpSession(false)); // keep an admin login in the same browser
        return http.build();
    }

    private static AuthenticationManager manager(UserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    private static HttpSessionSecurityContextRepository contextRepository(String role) {
        HttpSessionSecurityContextRepository repository = new HttpSessionSecurityContextRepository();
        repository.setSpringSecurityContextKey("SPRING_SECURITY_CONTEXT_" + role);
        return repository;
    }
}
