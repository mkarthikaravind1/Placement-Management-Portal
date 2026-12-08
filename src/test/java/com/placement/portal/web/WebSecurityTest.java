package com.placement.portal.web;

import com.placement.portal.entity.Application;
import com.placement.portal.repository.ApplicationRepository;
import com.placement.portal.support.PortalFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static com.placement.portal.support.PortalFixture.PASSWORD;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Security rules of the web pages, with real form logins against an H2 database:
// the three separate logins, recruiter company isolation and CSRF protection.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WebSecurityTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ApplicationContext ctx;
    @Autowired
    private ApplicationRepository applicationRepository;

    private PortalFixture f;

    @BeforeEach
    void seed() {
        f = PortalFixture.seed(ctx);
    }

    private MockHttpSession login(String area, String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/" + area + "/login").with(csrf())
                        .param("email", email).param("password", PASSWORD))
                .andExpect(redirectedUrl("/" + area + "/dashboard"))
                .andReturn().getRequest().getSession(false);
    }

    // --- Pages anyone can open ---

    @Test
    void publicPagesOpenWithoutLogin() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/student/login")).andExpect(status().isOk());
        mvc.perform(get("/admin/login")).andExpect(status().isOk());
        mvc.perform(get("/recruiter/login")).andExpect(status().isOk());
    }

    @Test
    void protectedAreasRedirectToTheirOwnLoginPage() throws Exception {
        mvc.perform(get("/admin/dashboard")).andExpect(redirectedUrl("/admin/login"));
        mvc.perform(get("/recruiter/dashboard")).andExpect(redirectedUrl("/recruiter/login"));
        mvc.perform(get("/student/dashboard")).andExpect(redirectedUrl("/student/login"));
    }

    @Test
    void wrongPasswordGoesBackToTheLoginPage() throws Exception {
        mvc.perform(post("/admin/login").with(csrf()).param("email", PortalFixture.ADMIN).param("password", "nope"))
                .andExpect(redirectedUrl("/admin/login?error"));
    }

    // --- Role isolation: each login only opens its own area ---

    @Test
    void studentLoginDoesNotOpenAdminOrRecruiterArea() throws Exception {
        MockHttpSession student = login("student", PortalFixture.STUDENT_ASHA);
        mvc.perform(get("/student/dashboard").session(student)).andExpect(status().isOk());
        mvc.perform(get("/admin/dashboard").session(student)).andExpect(redirectedUrl("/admin/login"));
        mvc.perform(get("/recruiter/dashboard").session(student)).andExpect(redirectedUrl("/recruiter/login"));
    }

    @Test
    void adminLoginDoesNotOpenStudentArea() throws Exception {
        MockHttpSession admin = login("admin", PortalFixture.ADMIN);
        mvc.perform(get("/admin/dashboard").session(admin)).andExpect(status().isOk());
        mvc.perform(get("/student/dashboard").session(admin)).andExpect(redirectedUrl("/student/login"));
    }

    @Test
    void studentCredentialsDoNotWorkOnTheAdminLogin() throws Exception {
        mvc.perform(post("/admin/login").with(csrf())
                        .param("email", PortalFixture.STUDENT_ASHA).param("password", PASSWORD))
                .andExpect(redirectedUrl("/admin/login?error"));
    }

    @Test
    void loggingOutOfOneAreaKeepsTheOtherLogin() throws Exception {
        MockHttpSession session = login("admin", PortalFixture.ADMIN);
        mvc.perform(post("/student/login").session(session).with(csrf())
                .param("email", PortalFixture.STUDENT_ASHA).param("password", PASSWORD));
        mvc.perform(post("/student/logout").session(session).with(csrf()));
        mvc.perform(get("/admin/dashboard").session(session)).andExpect(status().isOk());
        mvc.perform(get("/student/dashboard").session(session)).andExpect(redirectedUrl("/student/login"));
    }

    // --- Recruiter company isolation ---

    @Test
    void recruiterSeesOwnJobButNotAnotherCompanysJob() throws Exception {
        MockHttpSession recruiter = login("recruiter", PortalFixture.RECRUITER_ACME);
        mvc.perform(get("/recruiter/jobs/{id}", f.acmeOpenJob.getId()).session(recruiter))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Asha Rao")));
        mvc.perform(get("/recruiter/jobs/{id}", f.globexOpenJob.getId()).session(recruiter))
                .andExpect(redirectedUrl("/recruiter/dashboard"))
                .andExpect(flash().attribute("error", "Job not found"));
    }

    @Test
    void recruiterCannotMoveAnotherCompanysApplicant() throws Exception {
        MockHttpSession recruiter = login("recruiter", PortalFixture.RECRUITER_ACME);
        mvc.perform(post("/recruiter/applications/{id}/status", f.benAtGlobex.getId()).session(recruiter).with(csrf())
                        .param("status", "SHORTLISTED"))
                .andExpect(status().isForbidden());
        assertEquals(Application.Status.APPLIED,
                applicationRepository.findById(f.benAtGlobex.getId()).orElseThrow().getStatus());

        mvc.perform(post("/recruiter/applications/{id}/status", f.ashaAtAcme.getId()).session(recruiter).with(csrf())
                        .param("status", "SHORTLISTED"))
                .andExpect(redirectedUrl("/recruiter/jobs/" + f.acmeOpenJob.getId()));
        assertEquals(Application.Status.SHORTLISTED,
                applicationRepository.findById(f.ashaAtAcme.getId()).orElseThrow().getStatus());
    }

    @Test
    void switchedOffRecruiterCannotLogIn() throws Exception {
        var recruiters = ctx.getBean(com.placement.portal.repository.RecruiterRepository.class);
        var account = recruiters.findByEmail(PortalFixture.RECRUITER_ACME).orElseThrow();
        account.setActive(false);
        recruiters.saveAndFlush(account);
        mvc.perform(post("/recruiter/login").with(csrf())
                        .param("email", PortalFixture.RECRUITER_ACME).param("password", PASSWORD))
                .andExpect(redirectedUrl("/recruiter/login?error"));
    }

    // --- CSRF ---

    @Test
    void loginWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/student/login").param("email", PortalFixture.STUDENT_ASHA).param("password", PASSWORD))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminStatusChangeNeedsACsrfToken() throws Exception {
        MockHttpSession admin = login("admin", PortalFixture.ADMIN);
        mvc.perform(post("/admin/applications/update-status/{id}", f.ashaAtAcme.getId()).session(admin)
                        .param("status", "SHORTLISTED"))
                .andExpect(status().isForbidden());
        assertEquals(Application.Status.APPLIED,
                applicationRepository.findById(f.ashaAtAcme.getId()).orElseThrow().getStatus());

        mvc.perform(post("/admin/applications/update-status/{id}", f.ashaAtAcme.getId()).session(admin).with(csrf())
                        .param("status", "SHORTLISTED"))
                .andExpect(redirectedUrl("/admin/applications"));
        assertEquals(Application.Status.SHORTLISTED,
                applicationRepository.findById(f.ashaAtAcme.getId()).orElseThrow().getStatus());
    }

    @Test
    void studentCannotWithdrawWithoutACsrfToken() throws Exception {
        MockHttpSession student = login("student", PortalFixture.STUDENT_ASHA);
        mvc.perform(post("/student/applications/{id}/withdraw", f.ashaAtAcme.getId()).session(student))
                .andExpect(status().isForbidden());
        assertEquals(Application.Status.APPLIED,
                applicationRepository.findById(f.ashaAtAcme.getId()).orElseThrow().getStatus());
    }
}
