package com.placement.portal.security;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DefaultAuthenticationEventPublisher;
import org.springframework.security.authentication.LockedException;
import com.placement.portal.service.LoginAttemptService;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

// Security for the REST API (/api/**). These chains run before the web-page chains in SecurityConfig.
//  - Stateless HTTP Basic: every call sends "Authorization: Basic ..." with the email and password
//    of an account. No session is created or read, so a browser's portal login cookie gives no access
//    to the API.
//  - CSRF is off for /api/** because nothing is authenticated by a cookie: a forged cross-site request
//    carries no credentials. The 401 answer deliberately has no "WWW-Authenticate: Basic" header, so
//    browsers never show a login popup and never cache Basic credentials that they would then send
//    automatically.
//  - Each role has its own URL prefix and account table, like the web logins.
//  - Errors are JSON problem details (401 / 403), not login-page redirects. An email locked by the
//    login lockout (too many wrong passwords) gets 429 Too Many Requests with Retry-After.
@Configuration
public class ApiSecurityConfig {

    private final ApplicationEventPublisher eventPublisher;
    private final LoginAttemptService loginAttempts;

    public ApiSecurityConfig(ApplicationEventPublisher eventPublisher, LoginAttemptService loginAttempts) {
        this.eventPublisher = eventPublisher;
        this.loginAttempts = loginAttempts;
    }

    @Bean
    @Order(-3)
    public SecurityFilterChain adminApiChain(HttpSecurity http, PortalUserDetailsServices services,
            PasswordEncoder encoder) throws Exception {
        return roleChain(http, "/api/admin/**", services.admins(), encoder, "ADMIN");
    }

    @Bean
    @Order(-2)
    public SecurityFilterChain recruiterApiChain(HttpSecurity http, PortalUserDetailsServices services,
            PasswordEncoder encoder) throws Exception {
        return roleChain(http, "/api/recruiter/**", services.recruiters(), encoder, "RECRUITER");
    }

    @Bean
    @Order(-1)
    public SecurityFilterChain studentApiChain(HttpSecurity http, PortalUserDetailsServices services,
            PasswordEncoder encoder) throws Exception {
        return roleChain(http, "/api/student/**", services.students(), encoder, "STUDENT");
    }

    // The rest of /api/**: public reads only
    @Bean
    @Order(0)
    public SecurityFilterChain publicApiChain(HttpSecurity http) throws Exception {
        stateless(http.securityMatcher("/api/**"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/jobs", "/api/jobs/**").permitAll()
                        .anyRequest().denyAll());
        return http.build();
    }

    private SecurityFilterChain roleChain(HttpSecurity http, String pattern, UserDetailsService users,
            PasswordEncoder encoder, String role) throws Exception {
        stateless(http.securityMatcher(pattern))
                .authenticationManager(manager(users, encoder, role))
                .authorizeHttpRequests(auth -> auth.anyRequest().hasRole(role))
                .httpBasic(basic -> basic.authenticationEntryPoint(unauthorized()));
        return http.build();
    }

    private HttpSecurity stateless(HttpSecurity http) throws Exception {
        return http
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityContext(c -> c.securityContextRepository(new RequestAttributeSecurityContextRepository()))
                .requestCache(cache -> cache.disable())
                .csrf(csrf -> csrf.disable())
                .logout(logout -> logout.disable())
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized()).accessDeniedHandler(FORBIDDEN));
    }

    // Failed API logins go to the audit log like failed web logins. Successful ones do not:
    // every API call authenticates, which would flood the log.
    // Same lockout as the web login of that role (shared counts: wrong passwords on the
    // admin login page and on /api/admin/** add up)
    private AuthenticationManager manager(UserDetailsService users, PasswordEncoder encoder, String area) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        ProviderManager manager = new ProviderManager(new LockoutAuthenticationProvider(provider, area, loginAttempts));
        manager.setAuthenticationEventPublisher(new DefaultAuthenticationEventPublisher(eventPublisher) {
            @Override
            public void publishAuthenticationSuccess(Authentication authentication) {
                // not audited, see above
            }
        });
        return manager;
    }

    private AuthenticationEntryPoint unauthorized() {
        return (request, response, e) -> {
            if (e instanceof LockedException) {
                response.setHeader("Retry-After", String.valueOf(loginAttempts.getLockMinutes() * 60));
                problem(response, HttpStatus.TOO_MANY_REQUESTS, "Too many failed sign-in attempts for this account. "
                        + "Try again in " + loginAttempts.getLockMinutes() + " minutes.");
            } else {
                problem(response, HttpStatus.UNAUTHORIZED,
                        "Sign in with HTTP Basic (the email and password of an account for this part of the API)");
            }
        };
    }

    private static final AccessDeniedHandler FORBIDDEN = (request, response, e) ->
            problem(response, HttpStatus.FORBIDDEN, "This account may not use this part of the API");

    private static void problem(HttpServletResponse response, HttpStatus status, String detail) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + status.getReasonPhrase()
                + "\",\"status\":" + status.value() + ",\"detail\":\"" + detail + "\"}");
    }
}
