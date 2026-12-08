package com.placement.portal.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DefaultAuthenticationEventPublisher;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.web.authentication.ExceptionMappingAuthenticationFailureHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import com.placement.portal.service.LoginAttemptService;

import java.util.Map;

// Spring Security setup.
//  - Three independent logins (admin, recruiter, student), each with its own login page,
//    account table and security-context key in the session, so they can all be logged in
//    in the same browser and logging out of one keeps the others.
//  - Passwords are checked with BCrypt (PasswordEncoder bean in config/PasswordConfig).
//  - CSRF protection is on: Thymeleaf adds the hidden token to every th:action form.
//  - Students get an optional "Remember me" cookie.
//  - Login lockout: repeated wrong passwords lock that email for a while (LockoutAuthenticationProvider);
//    the login page then shows "?locked" instead of "?error".
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final ApplicationEventPublisher eventPublisher;
    private final LoginAttemptService loginAttempts;

    public SecurityConfig(ApplicationEventPublisher eventPublisher, LoginAttemptService loginAttempts) {
        this.eventPublisher = eventPublisher;
        this.loginAttempts = loginAttempts;
    }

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
                .authenticationManager(manager(services.admins(), encoder, "ADMIN"))
                .securityContext(c -> c.securityContextRepository(contextRepository("ADMIN")))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin/login").permitAll()
                        .anyRequest().hasRole("ADMIN"))
                .formLogin(form -> form
                        .loginPage("/admin/login")
                        .loginProcessingUrl("/admin/login")
                        .usernameParameter("email")
                        .defaultSuccessUrl("/admin/dashboard", true)
                        .failureHandler(failureHandler("/admin/login"))
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/admin/logout")
                        .logoutSuccessUrl("/?logout")
                        .invalidateHttpSession(false)); // keep a student login in the same browser
        return http.build();
    }

    // --- Recruiter area: /recruiter/** ---
    @Bean
    @Order(2)
    public SecurityFilterChain recruiterChain(HttpSecurity http, PortalUserDetailsServices services,
            PasswordEncoder encoder) throws Exception {
        http.securityMatcher("/recruiter/**")
                .authenticationManager(manager(services.recruiters(), encoder, "RECRUITER"))
                .securityContext(c -> c.securityContextRepository(contextRepository("RECRUITER")))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/recruiter/login", "/recruiter/forgot-password",
                                "/recruiter/reset-password").permitAll()
                        .anyRequest().hasRole("RECRUITER"))
                .formLogin(form -> form
                        .loginPage("/recruiter/login")
                        .loginProcessingUrl("/recruiter/login")
                        .usernameParameter("email")
                        .defaultSuccessUrl("/recruiter/dashboard", true)
                        .failureHandler(failureHandler("/recruiter/login"))
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/recruiter/logout")
                        .logoutSuccessUrl("/?logout")
                        .invalidateHttpSession(false));
        return http.build();
    }

    // --- Everything else: home page, student area ---
    @Bean
    @Order(3)
    public SecurityFilterChain studentChain(HttpSecurity http, PortalUserDetailsServices services,
            PasswordEncoder encoder,
            @Value("${portal.remember-me.key:change-this-remember-me-key}") String rememberMeKey)
            throws Exception {
        UserDetailsService students = services.students();
        http.authenticationManager(manager(students, encoder, "STUDENT"))
                .securityContext(c -> c.securityContextRepository(contextRepository("STUDENT")))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/student/login", "/student/register",
                                "/student/forgot-password", "/student/reset-password").permitAll()
                        .requestMatchers("/student/**").hasRole("STUDENT")
                        .anyRequest().permitAll())
                .formLogin(form -> form
                        .loginPage("/student/login")
                        .loginProcessingUrl("/student/login")
                        .usernameParameter("email")
                        .defaultSuccessUrl("/student/dashboard", true)
                        .failureHandler(failureHandler("/student/login"))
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

    private AuthenticationManager manager(UserDetailsService users, PasswordEncoder encoder, String area) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        ProviderManager manager = new ProviderManager(new LockoutAuthenticationProvider(provider, area, loginAttempts));
        // publish success / failure events so LoginAuditListener can write them to the audit log
        manager.setAuthenticationEventPublisher(new DefaultAuthenticationEventPublisher(eventPublisher));
        return manager;
    }

    // Wrong password -> loginPage?error, locked email -> loginPage?locked
    private static ExceptionMappingAuthenticationFailureHandler failureHandler(String loginPage) {
        ExceptionMappingAuthenticationFailureHandler handler = new ExceptionMappingAuthenticationFailureHandler();
        handler.setDefaultFailureUrl(loginPage + "?error");
        handler.setExceptionMappings(Map.of(LockedException.class.getName(), loginPage + "?locked"));
        return handler;
    }

    private static HttpSessionSecurityContextRepository contextRepository(String role) {
        HttpSessionSecurityContextRepository repository = new HttpSessionSecurityContextRepository();
        repository.setSpringSecurityContextKey("SPRING_SECURITY_CONTEXT_" + role);
        return repository;
    }
}
