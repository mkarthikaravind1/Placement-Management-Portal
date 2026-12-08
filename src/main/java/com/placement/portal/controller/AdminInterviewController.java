package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Interview;
import com.placement.portal.security.PortalUser;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.AuditService;
import com.placement.portal.service.InterviewService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// Admin: interview calendar, scheduling and cancelling; plus the audit log page
@Controller
@RequestMapping("/admin")
public class AdminInterviewController {

    private final InterviewService interviewService;
    private final ApplicationService applicationService;
    private final AuditService auditService;

    public AdminInterviewController(InterviewService interviewService, ApplicationService applicationService,
            AuditService auditService) {
        this.interviewService = interviewService;
        this.applicationService = applicationService;
        this.auditService = auditService;
    }

    @GetMapping("/interviews")
    public String interviews(Model model) {
        List<Interview> all = interviewService.recentAndUpcoming();
        LocalDateTime now = LocalDateTime.now();
        model.addAttribute("upcoming", all.stream().filter(Interview::isUpcoming).toList());
        model.addAttribute("past", all.stream().filter(i -> !i.isUpcoming()).toList().reversed());
        model.addAttribute("now", now);
        return "admin/interviews";
    }

    @GetMapping("/applications/{id}/interviews/new")
    public String scheduleForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Application> app = applicationService.findById(id);
        if (app.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Application not found");
            return "redirect:/admin/applications";
        }
        return form(model, app.get(), null);
    }

    @PostMapping("/applications/{id}/interviews")
    public String schedule(@PathVariable Long id, @ModelAttribute InterviewForm form,
            @AuthenticationPrincipal PortalUser admin, Model model, RedirectAttributes redirectAttributes) {
        InterviewService.Result result = interviewService.schedule(id, form.toForm(), admin.getEmail(), null);
        if (!result.ok()) {
            Optional<Application> app = applicationService.findById(id);
            if (app.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", result.error());
                return "redirect:/admin/applications";
            }
            model.addAttribute("error", result.error());
            return form(model, app.get(), form);
        }
        redirectAttributes.addFlashAttribute("success", "Interview scheduled. "
                + result.interview().getApplication().getStudent().getName() + " has been emailed a calendar invite.");
        return "redirect:/admin/interviews";
    }

    @PostMapping("/interviews/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        InterviewService.Result result = interviewService.cancel(id, null);
        redirectAttributes.addFlashAttribute(result.ok() ? "success" : "error",
                result.ok() ? "Interview cancelled and the student was told" : result.error());
        return "redirect:/admin/interviews";
    }

    private String form(Model model, Application app, InterviewForm form) {
        model.addAttribute("app", app);
        model.addAttribute("form", form != null ? form : InterviewForm.defaultsFor(app));
        model.addAttribute("rounds", InterviewService.ROUNDS);
        model.addAttribute("modes", Interview.Mode.values());
        model.addAttribute("existing", interviewService.byApplication(List.of(app)).getOrDefault(app.getId(), List.of()));
        model.addAttribute("formAction", "/admin/applications/" + app.getId() + "/interviews");
        model.addAttribute("backUrl", "/admin/pipeline?jobId=" + app.getJob().getId());
        return "admin/interview-form";
    }

    // --- Audit log ---

    @GetMapping("/audit")
    public String audit(@RequestParam(required = false) String role, @RequestParam(required = false) String action,
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "1") int page, Model model) {
        var result = auditService.search(role, action, q, page - 1, 30);
        model.addAttribute("entries", result.getContent());
        model.addAttribute("paged", Paged.ofPage(result, "/admin/audit", Paged.params("role", role, "action", action, "q", q)));
        model.addAttribute("actions", auditService.actions());
        model.addAttribute("role", role);
        model.addAttribute("action", action);
        model.addAttribute("q", q);
        return "admin/audit";
    }
}
