package com.placement.portal.api;

import com.placement.portal.api.dto.ApplicationDto;
import com.placement.portal.api.dto.InterviewDto;
import com.placement.portal.api.dto.PageResponse;
import com.placement.portal.api.dto.StatusChangeRequest;
import com.placement.portal.api.dto.StudentDto;
import com.placement.portal.entity.Application;
import com.placement.portal.security.PortalUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

// Placement-office lists and the one write action: moving an application (HTTP Basic, admin account)
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "Placement office: students, applications, interviews")
@SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
public class AdminApiController {

    private final ApiService api;

    public AdminApiController(ApiService api) {
        this.api = api;
    }

    @GetMapping("/students")
    @Operation(summary = "Students, by name", description = "q searches name, roll number, email and skills")
    public PageResponse<StudentDto> students(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String department,
            @Parameter(description = "true = has an offer, false = no offer yet") @RequestParam(required = false) Boolean placed,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return api.students(q, department, placed, page, size);
    }

    @GetMapping("/applications")
    @Operation(summary = "Applications", description = "q searches student, roll number, email, job and company")
    public PageResponse<ApplicationDto> applications(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Application.Status status,
            @RequestParam(required = false) Long jobId,
            @Parameter(description = "newest (default), oldest, student, company or status")
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return api.applications(q, status, jobId, sort, page, size);
    }

    @GetMapping("/interviews")
    @Operation(summary = "Interviews in a time window",
            description = "Defaults to one week ago until two months ahead. Times are ISO date-times, e.g. 2026-12-01T09:00")
    public List<InterviewDto> interviews(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return api.interviews(from, to);
    }

    @PatchMapping("/applications/{id}/status")
    @Operation(summary = "Move an application to another stage",
            description = "Forward only through the pipeline, or to REJECTED. The student is notified. "
                    + "409 if the move is not allowed, 404 if there is no such application.")
    public ApplicationDto changeStatus(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest request,
            @AuthenticationPrincipal PortalUser admin) {
        return api.changeStatus(id, request.status(), request.note(), admin.getEmail(), null);
    }
}
