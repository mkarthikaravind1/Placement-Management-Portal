package com.placement.portal.api;

import com.placement.portal.api.dto.ApplicationDto;
import com.placement.portal.api.dto.InterviewDto;
import com.placement.portal.api.dto.StudentDto;
import com.placement.portal.security.PortalUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// The signed-in student's own data (HTTP Basic with a student account)
@RestController
@RequestMapping("/api/student")
@Tag(name = "Student", description = "The signed-in student's own profile, applications and interviews")
@SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
public class StudentApiController {

    private final ApiService api;

    public StudentApiController(ApiService api) {
        this.api = api;
    }

    @GetMapping("/me")
    @Operation(summary = "My profile")
    public StudentDto me(@AuthenticationPrincipal PortalUser user) {
        return api.student(user.getId());
    }

    @GetMapping("/applications")
    @Operation(summary = "My applications, newest first")
    public List<ApplicationDto> applications(@AuthenticationPrincipal PortalUser user) {
        return api.applicationsOf(user.getId());
    }

    @GetMapping("/interviews")
    @Operation(summary = "My upcoming interviews")
    public List<InterviewDto> interviews(@AuthenticationPrincipal PortalUser user) {
        return api.upcomingInterviewsOf(user.getId());
    }
}
