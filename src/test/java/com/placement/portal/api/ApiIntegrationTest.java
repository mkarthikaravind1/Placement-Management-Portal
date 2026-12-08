package com.placement.portal.api;

import com.placement.portal.entity.Application;
import com.placement.portal.repository.ApplicationRepository;
import com.placement.portal.repository.ApplicationStatusHistoryRepository;
import com.placement.portal.support.PortalFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static com.placement.portal.support.PortalFixture.PASSWORD;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// The REST API end to end: Spring Security chains, controllers, services and an H2 database.
// Each test runs in a transaction that is rolled back afterwards.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ApplicationContext ctx;
    @Autowired
    private ApplicationRepository applicationRepository;
    @Autowired
    private ApplicationStatusHistoryRepository historyRepository;

    private PortalFixture f;

    @BeforeEach
    void seed() {
        f = PortalFixture.seed(ctx);
    }

    private static RequestPostProcessor as(String email) {
        return httpBasic(email, PASSWORD);
    }

    private static String statusBody(String status) {
        return "{\"status\":\"" + status + "\",\"note\":\"via API\"}";
    }

    // --- Public jobs ---

    @Test
    void openJobsArePublicAndExcludeClosedJobs() throws Exception {
        mvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[*].title", hasItem("Java Developer")))
                .andExpect(jsonPath("$[*].title", not(hasItem("Old Role"))))
                .andExpect(jsonPath("$[*].open", everyItem(is(true))));
    }

    @Test
    void singleJobIncludesCompanyAndUnknownJobIs404() throws Exception {
        mvc.perform(get("/api/jobs/{id}", f.acmeOpenJob.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.company.name").value("Acme Corp"))
                .andExpect(jsonPath("$.packageLpa").value(7.5));
        mvc.perform(get("/api/jobs/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Job not found"));
    }

    @Test
    void writesToThePublicPartAreDenied() throws Exception {
        // anonymous caller -> 401 (no account could ever do this either)
        mvc.perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // --- Authentication and role isolation ---

    @Test
    void adminApiNeedsCredentialsAndNeverTriggersABrowserLoginPopup() throws Exception {
        mvc.perform(get("/api/admin/students"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        mvc.perform(get("/api/admin/students").with(httpBasic(PortalFixture.ADMIN, "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void eachRoleOnlyReachesItsOwnPartOfTheApi() throws Exception {
        // a student's credentials are checked against the admin table, so they do not match at all
        mvc.perform(get("/api/admin/students").with(as(PortalFixture.STUDENT_ASHA)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/student/me").with(as(PortalFixture.ADMIN)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/recruiter/jobs").with(as(PortalFixture.STUDENT_ASHA)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/students").with(as(PortalFixture.RECRUITER_ACME)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiCallsAreStatelessAndCreateNoSession() throws Exception {
        MvcResult result = mvc.perform(get("/api/admin/students").with(as(PortalFixture.ADMIN)))
                .andExpect(status().isOk())
                .andReturn();
        assertNull(result.getRequest().getSession(false));
        assertNull(result.getResponse().getCookie("JSESSIONID"));
    }

    @Test
    void aWebLoginSessionGivesNoAccessToTheApi() throws Exception {
        MockHttpSession session = (MockHttpSession) mvc.perform(post("/admin/login").with(csrf())
                        .param("email", PortalFixture.ADMIN).param("password", PASSWORD))
                .andExpect(redirectedUrl("/admin/dashboard"))
                .andReturn().getRequest().getSession(false);
        mvc.perform(get("/admin/dashboard").session(session)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/students").session(session))
                .andExpect(status().isUnauthorized());
    }

    // --- Student ---

    @Test
    void studentSeesOnlyTheirOwnProfileApplicationsAndInterviews() throws Exception {
        mvc.perform(get("/api/student/me").with(as(PortalFixture.STUDENT_ASHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rollNumber").value("T001"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.skills", hasItem("Java")));
        mvc.perform(get("/api/student/applications").with(as(PortalFixture.STUDENT_ASHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].job.company.name").value("Acme Corp"))
                .andExpect(jsonPath("$[0].status").value("APPLIED"));
        mvc.perform(get("/api/student/interviews").with(as(PortalFixture.STUDENT_ASHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].round").value("TECHNICAL"));
        mvc.perform(get("/api/student/interviews").with(as(PortalFixture.STUDENT_BEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // --- Admin ---

    @Test
    void adminListsStudentsWithPagingAndSearch() throws Exception {
        mvc.perform(get("/api/admin/students").param("size", "1").with(as(PortalFixture.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(get("/api/admin/students").param("q", "ben").with(as(PortalFixture.ADMIN)))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].name").value("Ben Thomas"));
    }

    @Test
    void adminFiltersApplicationsByJobAndStatus() throws Exception {
        mvc.perform(get("/api/admin/applications").param("jobId", f.globexOpenJob.getId().toString())
                        .with(as(PortalFixture.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].student.name").value("Ben Thomas"));
        mvc.perform(get("/api/admin/applications").param("status", "SELECTED").with(as(PortalFixture.ADMIN)))
                .andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/admin/applications").param("status", "NOT_A_STAGE").with(as(PortalFixture.ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void adminListsInterviewsInAWindow() throws Exception {
        mvc.perform(get("/api/admin/interviews").with(as(PortalFixture.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].studentName").value("Asha Rao"));
        mvc.perform(get("/api/admin/interviews").param("from", "2020-01-01T00:00").param("to", "2020-02-01T00:00")
                        .with(as(PortalFixture.ADMIN)))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/admin/interviews").param("from", "2020-02-01T00:00").param("to", "2020-01-01T00:00")
                        .with(as(PortalFixture.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminMovesAnApplicationForwardWithoutACsrfToken() throws Exception {
        mvc.perform(patch("/api/admin/applications/{id}/status", f.ashaAtAcme.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(statusBody("SHORTLISTED"))
                        .with(as(PortalFixture.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"))
                .andExpect(jsonPath("$.statusLabel").value("Shortlisted"));
        assertEquals(Application.Status.SHORTLISTED,
                applicationRepository.findById(f.ashaAtAcme.getId()).orElseThrow().getStatus());
        assertEquals(1, historyRepository.findByApplicationIds(java.util.List.of(f.ashaAtAcme.getId())).size());
    }

    @Test
    void statusChangeErrorsAreProblemDetails() throws Exception {
        // the pipeline only moves forward
        mvc.perform(patch("/api/admin/applications/{id}/status", f.ashaAtAcme.getId())
                .contentType(MediaType.APPLICATION_JSON).content(statusBody("HR")).with(as(PortalFixture.ADMIN)));
        mvc.perform(patch("/api/admin/applications/{id}/status", f.ashaAtAcme.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(statusBody("SHORTLISTED"))
                        .with(as(PortalFixture.ADMIN)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("only moves forward")));
        mvc.perform(patch("/api/admin/applications/{id}/status", 999_999)
                        .contentType(MediaType.APPLICATION_JSON).content(statusBody("SHORTLISTED"))
                        .with(as(PortalFixture.ADMIN)))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/admin/applications/{id}/status", f.ashaAtAcme.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(statusBody("PROMOTED"))
                        .with(as(PortalFixture.ADMIN)))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/admin/applications/{id}/status", f.ashaAtAcme.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"no status\"}")
                        .with(as(PortalFixture.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    // --- Recruiter: own company only ---

    @Test
    void recruiterSeesOnlyTheirCompanysJobsAndApplicants() throws Exception {
        mvc.perform(get("/api/recruiter/jobs").with(as(PortalFixture.RECRUITER_ACME)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].company.name", everyItem(is("Acme Corp"))));
        mvc.perform(get("/api/recruiter/jobs/{id}/applications", f.acmeOpenJob.getId())
                        .with(as(PortalFixture.RECRUITER_ACME)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].student.name").value("Asha Rao"));
        mvc.perform(get("/api/recruiter/jobs/{id}/applications", f.globexOpenJob.getId())
                        .with(as(PortalFixture.RECRUITER_ACME)))
                .andExpect(status().isNotFound());
    }

    @Test
    void recruiterCannotMoveAnotherCompanysApplicant() throws Exception {
        mvc.perform(patch("/api/recruiter/applications/{id}/status", f.benAtGlobex.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(statusBody("SHORTLISTED"))
                        .with(as(PortalFixture.RECRUITER_ACME)))
                .andExpect(status().isNotFound());
        assertEquals(Application.Status.APPLIED,
                applicationRepository.findById(f.benAtGlobex.getId()).orElseThrow().getStatus());

        mvc.perform(patch("/api/recruiter/applications/{id}/status", f.benAtGlobex.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(statusBody("SHORTLISTED"))
                        .with(as(PortalFixture.RECRUITER_GLOBEX)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));
    }

    // --- OpenAPI / Swagger UI ---

    @Test
    void openApiDescribesOnlyTheJsonApi() throws Exception {
        mvc.perform(get("/v3/api-docs/portal-api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/admin/applications/{id}/status'].patch").exists())
                .andExpect(jsonPath("$.paths['/api/jobs'].get").exists())
                .andExpect(jsonPath("$.paths['/admin/dashboard']").doesNotExist())
                .andExpect(jsonPath("$.components.securitySchemes.basicAuth.scheme").value("basic"));
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
