package com.placement.portal.web;

import com.placement.portal.repository.AuditLogRepository;
import com.placement.portal.support.PortalFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static com.placement.portal.support.PortalFixture.PASSWORD;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Login lockout on the web login pages and the API (5 wrong passwords -> locked)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoginLockoutTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ApplicationContext ctx;

    @BeforeEach
    void seed() {
        PortalFixture.seed(ctx);
    }

    @AfterEach
    void cleanUp() {
        PortalFixture.clearLoginAttempts(ctx);
    }

    private void webLogin(String area, String email, String password, String expectedRedirect) throws Exception {
        mvc.perform(post("/" + area + "/login").with(csrf()).param("email", email).param("password", password))
                .andExpect(redirectedUrl(expectedRedirect));
    }

    @Test
    void fifthWrongPasswordLocksTheWebLoginEvenWithTheRightPassword() throws Exception {
        for (int i = 0; i < 4; i++) {
            webLogin("student", PortalFixture.STUDENT_ASHA, "wrong", "/student/login?error");
        }
        webLogin("student", PortalFixture.STUDENT_ASHA, "wrong", "/student/login?locked");
        webLogin("student", PortalFixture.STUDENT_ASHA, PASSWORD, "/student/login?locked");
        // other accounts and other login areas are not affected
        webLogin("student", PortalFixture.STUDENT_BEN, PASSWORD, "/student/dashboard");
        mvc.perform(get("/student/login").param("locked", ""))
                .andExpect(status().isOk());
    }

    @Test
    void unknownEmailsAreLockedTheSameWaySoAccountsCannotBeDiscovered() throws Exception {
        for (int i = 0; i < 4; i++) {
            webLogin("admin", "nobody@test.local", "guess", "/admin/login?error");
        }
        webLogin("admin", "nobody@test.local", "guess", "/admin/login?locked");
    }

    @Test
    void aSuccessfulLoginResetsTheCount() throws Exception {
        for (int i = 0; i < 4; i++) {
            webLogin("recruiter", PortalFixture.RECRUITER_ACME, "wrong", "/recruiter/login?error");
        }
        webLogin("recruiter", PortalFixture.RECRUITER_ACME, PASSWORD, "/recruiter/dashboard");
        for (int i = 0; i < 4; i++) {
            webLogin("recruiter", PortalFixture.RECRUITER_ACME, "wrong", "/recruiter/login?error");
        }
    }

    @Test
    void apiAnswers429WithRetryAfterOnceLocked() throws Exception {
        for (int i = 0; i < 4; i++) {
            mvc.perform(get("/api/admin/students").with(httpBasic(PortalFixture.ADMIN, "wrong")))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/api/admin/students").with(httpBasic(PortalFixture.ADMIN, "wrong")))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "900"))
                .andExpect(jsonPath("$.status").value(429));
        mvc.perform(get("/api/admin/students").with(httpBasic(PortalFixture.ADMIN, PASSWORD)))
                .andExpect(status().isTooManyRequests());
        // the web login of the same area shares the count
        webLogin("admin", PortalFixture.ADMIN, PASSWORD, "/admin/login?locked");
    }

    @Test
    void lockingIsAudited() throws Exception {
        for (int i = 0; i < 5; i++) {
            webLogin("student", PortalFixture.STUDENT_BEN, "wrong", i < 4 ? "/student/login?error" : "/student/login?locked");
        }
        var entries = ctx.getBean(AuditLogRepository.class)
                .search("STUDENT", "LOGIN_FAILED", "%ben@student.test%", PageRequest.of(0, 10)).getContent();
        assertTrue(entries.stream().anyMatch(e -> "Locked".equals(e.getDetails())), "a LOGIN_FAILED entry says Locked");
    }
}
