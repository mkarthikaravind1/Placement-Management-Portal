package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Job;
import com.placement.portal.security.PortalUser;
import com.placement.portal.service.AnalyticsService;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.JobService;
import com.placement.portal.service.PolicyService;
import com.placement.portal.service.SkillService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Admin tools beyond plain CRUD: the hiring pipeline board, analytics and the placement policy.
@Controller
@RequestMapping("/admin")
public class AdminInsightsController {

    private final JobService jobService;
    private final ApplicationService applicationService;
    private final AnalyticsService analyticsService;
    private final PolicyService policyService;
    private final SkillService skillService;
    private final com.placement.portal.service.AuditService auditService;

    public AdminInsightsController(JobService jobService,
            ApplicationService applicationService,
            AnalyticsService analyticsService,
            PolicyService policyService,
            SkillService skillService,
            com.placement.portal.service.AuditService auditService) {
        this.auditService = auditService;
        this.skillService = skillService;
        this.jobService = jobService;
        this.applicationService = applicationService;
        this.analyticsService = analyticsService;
        this.policyService = policyService;
    }

    // --- Hiring pipeline (Kanban board) ---

    @GetMapping("/pipeline")
    public String pipeline(@RequestParam(required = false) Long jobId, Model model) {
        List<Job> jobs = jobService.findAll();
        model.addAttribute("jobs", jobs);
        if (jobId == null && !jobs.isEmpty()) {
            jobId = jobs.get(0).getId();
        }
        Optional<Job> jobOpt = jobId == null ? Optional.empty() : jobService.findById(jobId);
        if (jobOpt.isEmpty()) {
            return "admin/pipeline";
        }

        // One column per stage, cards in application order
        Map<Application.Status, List<Application>> columns = new LinkedHashMap<>();
        for (Application.Status stage : Application.Status.pipeline()) {
            columns.put(stage, new java.util.ArrayList<>());
        }
        List<Application> withdrawn = new java.util.ArrayList<>();
        for (Application a : applicationService.findByJobId(jobOpt.get().getId())) {
            columns.getOrDefault(a.getStatus(), withdrawn).add(a);
        }
        Map<Long, SkillService.Match> matches = new java.util.HashMap<>();
        for (List<Application> list : columns.values()) {
            list.forEach(a -> matches.put(a.getId(), skillService.match(a.getStudent(), a.getJob())));
        }
        model.addAttribute("matches", matches);
        model.addAttribute("job", jobOpt.get());
        model.addAttribute("columns", columns);
        model.addAttribute("withdrawn", withdrawn);
        return "admin/pipeline";
    }

    // Called by the drag-and-drop board (fetch with the CSRF header); answers with JSON
    @PostMapping("/pipeline/move")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> move(@RequestParam Long applicationId,
            @RequestParam String status,
            @AuthenticationPrincipal PortalUser admin) {
        Application.Status target;
        try {
            target = Application.Status.valueOf(status);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "message", "Invalid stage"));
        }
        String result = applicationService.changeStatus(applicationId, target, admin.getEmail(), null);
        if (result.equals("success")) {
            return ResponseEntity.ok(Map.of("ok", true, "message", "Moved to " + target.getLabel()));
        }
        return ResponseEntity.status(422).body(Map.of("ok", false, "message", result));
    }

    // --- Analytics ---

    @GetMapping("/analytics")
    public String analytics(Model model) {
        AnalyticsService.Report report = analyticsService.build();
        model.addAttribute("report", report);
        model.addAttribute("highestText", lpaText(report.highestPackage()));
        model.addAttribute("medianText", lpaText(report.medianPackage()));
        model.addAttribute("averageText", lpaText(report.averagePackage()));
        // Plain lists for the charts (written into the page's JavaScript by Thymeleaf)
        model.addAttribute("deptLabels", report.departments().stream().map(AnalyticsService.DepartmentRow::department).toList());
        model.addAttribute("deptValues", report.departments().stream().map(AnalyticsService.DepartmentRow::percent).toList());
        model.addAttribute("companyLabels", report.offersByCompany().stream().map(AnalyticsService.LabelValue::label).toList());
        model.addAttribute("companyValues", report.offersByCompany().stream().map(AnalyticsService.LabelValue::value).toList());
        model.addAttribute("funnelLabels", report.funnel().stream().map(AnalyticsService.LabelValue::label).toList());
        model.addAttribute("funnelValues", report.funnel().stream().map(AnalyticsService.LabelValue::value).toList());
        return "admin/analytics";
    }

    private static String lpaText(Double lpa) {
        return lpa == null ? "—" : Job.formatLpa(lpa);
    }

    // --- Placement policy ---

    @GetMapping("/policy")
    public String policy(Model model) {
        model.addAttribute("policy", policyService.get());
        return "admin/policy";
    }

    @PostMapping("/policy")
    public String updatePolicy(@RequestParam(defaultValue = "false") boolean oneOfferEnabled,
            @RequestParam Double dreamPackageLpa,
            RedirectAttributes redirectAttributes) {
        String result = policyService.update(oneOfferEnabled, dreamPackageLpa);
        if (result.equals("success")) {
            auditService.record("POLICY_UPDATED", "One offer rule " + (oneOfferEnabled ? "on" : "off")
                    + ", dream package " + dreamPackageLpa + " LPA");
            redirectAttributes.addFlashAttribute("success", "Placement policy saved");
        } else {
            redirectAttributes.addFlashAttribute("error", result);
        }
        return "redirect:/admin/policy";
    }
}
