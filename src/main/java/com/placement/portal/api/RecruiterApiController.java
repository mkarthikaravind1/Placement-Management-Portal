package com.placement.portal.api;

import com.placement.portal.api.dto.ApplicationDto;
import com.placement.portal.api.dto.JobDto;
import com.placement.portal.api.dto.StatusChangeRequest;
import com.placement.portal.security.PortalUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// A recruiter sees and moves only their own company's jobs and applicants (HTTP Basic, recruiter account).
// Anything belonging to another company answers 404, exactly like something that does not exist.
@RestController
@RequestMapping("/api/recruiter")
@Tag(name = "Recruiter", description = "A company's own jobs and applicants")
@SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
public class RecruiterApiController {

    private final ApiService api;

    public RecruiterApiController(ApiService api) {
        this.api = api;
    }

    @GetMapping("/jobs")
    @Operation(summary = "My company's jobs, latest deadline first")
    public List<JobDto> jobs(@AuthenticationPrincipal PortalUser recruiter) {
        return api.companyJobs(recruiter.getCompanyId());
    }

    @GetMapping("/jobs/{id}/applications")
    @Operation(summary = "Applicants for one of my company's jobs")
    public List<ApplicationDto> applications(@PathVariable Long id, @AuthenticationPrincipal PortalUser recruiter) {
        return api.companyJobApplications(recruiter.getCompanyId(), id);
    }

    @PatchMapping("/applications/{id}/status")
    @Operation(summary = "Move one of my company's applicants to another stage")
    public ApplicationDto changeStatus(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest request,
            @AuthenticationPrincipal PortalUser recruiter) {
        return api.changeStatus(id, request.status(), request.note(), recruiter.getEmail(),
                recruiter.getCompanyId());
    }
}
