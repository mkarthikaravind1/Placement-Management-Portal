package com.placement.portal.api;

import com.placement.portal.api.dto.JobDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Public, read-only: the jobs anyone can see on the portal
@RestController
@RequestMapping("/api/jobs")
@Tag(name = "Jobs", description = "Open job postings (no login needed)")
public class JobApiController {

    private final ApiService api;

    public JobApiController(ApiService api) {
        this.api = api;
    }

    @GetMapping
    @Operation(summary = "Jobs still open for applications, closing soonest first")
    public List<JobDto> openJobs() {
        return api.openJobs();
    }

    @GetMapping("/{id}")
    @Operation(summary = "One job, open or closed")
    public JobDto job(@PathVariable Long id) {
        return api.job(id);
    }
}
