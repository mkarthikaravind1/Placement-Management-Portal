package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Recruiter;
import com.placement.portal.repository.JobRepository;
import com.placement.portal.security.PortalUser;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.InterviewService;
import com.placement.portal.service.RecruiterService;
import com.placement.portal.service.ResumeService;
import com.placement.portal.service.SkillService;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// The recruiter portal. A recruiter only ever sees their own company's jobs and applicants:
// every page re-reads the account (so a switched-off account stops working at once) and
// checks that the job or application belongs to that company.
@Controller
@RequestMapping("/recruiter")
public class RecruiterController {

    private final RecruiterService recruiterService;
    private final JobRepository jobRepository;
    private final ApplicationService applicationService;
    private final SkillService skillService;
    private final ResumeService resumeService;
    private final InterviewService interviewService;

    public RecruiterController(RecruiterService recruiterService, JobRepository jobRepository,
            ApplicationService applicationService, SkillService skillService, ResumeService resumeService,
            InterviewService interviewService) {
        this.interviewService = interviewService;
        this.recruiterService = recruiterService;
        this.jobRepository = jobRepository;
        this.applicationService = applicationService;
        this.skillService = skillService;
        this.resumeService = resumeService;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "recruiter/login";
    }

    // Per-job numbers shown on the dashboard
    public record JobSummary(Job job, long applicants, long inProgress, long selected) {
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal PortalUser user, Model model) {
        Recruiter recruiter = current(user);
        List<JobSummary> summaries = new ArrayList<>();
        for (Job job : jobRepository.findByCompanyId(recruiter.getCompany().getId())) {
            List<Application> apps = applicationService.findByJobId(job.getId());
            summaries.add(new JobSummary(job, apps.size(),
                    apps.stream().filter(a -> !a.getStatus().isFinal()).count(),
                    apps.stream().filter(a -> a.getStatus() == Application.Status.SELECTED).count()));
        }
        summaries.sort(Comparator.comparing((JobSummary s) -> !s.job().isOpen())
                .thenComparing(s -> s.job().getDeadline()));
        model.addAttribute("recruiter", recruiter);
        model.addAttribute("summaries", summaries);
        return "recruiter/dashboard";
    }

    // Applicants for one job, best skill match first
    @GetMapping("/jobs/{id}")
    public String applicants(@PathVariable Long id, @RequestParam(required = false) String stage,
            @AuthenticationPrincipal PortalUser user, Model model, RedirectAttributes redirectAttributes) {
        Recruiter recruiter = current(user);
        Optional<Job> jobOpt = jobRepository.findById(id)
                .filter(j -> j.getCompany().getId().equals(recruiter.getCompany().getId()));
        if (jobOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Job not found");
            return "redirect:/recruiter/dashboard";
        }
        List<Application> all = applicationService.findByJobId(id);
        Map<Long, SkillService.Match> matches = new HashMap<>();
        all.forEach(a -> matches.put(a.getId(), skillService.match(a.getStudent(), a.getJob())));

        // Stage filter chips with counts
        Map<Application.Status, Long> counts = new LinkedHashMap<>();
        for (Application.Status s : Application.Status.values()) {
            long n = all.stream().filter(a -> a.getStatus() == s).count();
            if (n > 0) {
                counts.put(s, n);
            }
        }
        Application.Status filter = null;
        if (stage != null && !stage.isBlank()) {
            try {
                filter = Application.Status.valueOf(stage);
            } catch (IllegalArgumentException ignored) {
                // unknown stage: show everyone
            }
        }
        final Application.Status chosen = filter;
        List<Application> shown = new ArrayList<>(all.stream()
                .filter(a -> chosen == null || a.getStatus() == chosen).toList());
        shown.sort(Comparator.comparingInt((Application a) -> {
            SkillService.Match m = matches.get(a.getId());
            return m == null ? 0 : -m.percent();
        }).thenComparing(a -> -a.getStudent().getCgpa()));

        model.addAttribute("recruiter", recruiter);
        model.addAttribute("job", jobOpt.get());
        model.addAttribute("applications", shown);
        model.addAttribute("total", all.size());
        model.addAttribute("counts", counts);
        model.addAttribute("stage", chosen);
        model.addAttribute("matches", matches);
        model.addAttribute("interviews", interviewService.byApplication(all));
        return "recruiter/job";
    }

    @PostMapping("/applications/{id}/status")
    public String changeStatus(@PathVariable Long id, @RequestParam Application.Status status,
            @RequestParam(required = false) String note,
            @AuthenticationPrincipal PortalUser user, RedirectAttributes redirectAttributes) {
        Recruiter recruiter = current(user);
        Application application = owned(id, recruiter);
        String result = applicationService.changeStatus(id, status, recruiter.getEmail(), note);
        if (result.equals("success")) {
            redirectAttributes.addFlashAttribute("success",
                    application.getStudent().getName() + " moved to " + status.getLabel()
                            + ". They have been emailed.");
        } else {
            redirectAttributes.addFlashAttribute("error", result);
        }
        return "redirect:/recruiter/jobs/" + application.getJob().getId();
    }

    // --- Interviews ---

    @GetMapping("/applications/{id}/interviews/new")
    public String scheduleForm(@PathVariable Long id, @AuthenticationPrincipal PortalUser user, Model model) {
        Recruiter recruiter = current(user);
        return interviewForm(model, recruiter, owned(id, recruiter), null);
    }

    @PostMapping("/applications/{id}/interviews")
    public String schedule(@PathVariable Long id, @ModelAttribute InterviewForm form,
            @AuthenticationPrincipal PortalUser user, Model model, RedirectAttributes redirectAttributes) {
        Recruiter recruiter = current(user);
        Application application = owned(id, recruiter);
        InterviewService.Result result = interviewService.schedule(id, form.toForm(), recruiter.getEmail(),
                recruiter.getCompany().getId());
        if (!result.ok()) {
            model.addAttribute("error", result.error());
            return interviewForm(model, recruiter, application, form);
        }
        redirectAttributes.addFlashAttribute("success", "Interview scheduled. "
                + application.getStudent().getName() + " has been emailed a calendar invite.");
        return "redirect:/recruiter/jobs/" + application.getJob().getId();
    }

    @PostMapping("/interviews/{id}/cancel")
    public String cancelInterview(@PathVariable Long id, @RequestParam Long jobId,
            @AuthenticationPrincipal PortalUser user, RedirectAttributes redirectAttributes) {
        Recruiter recruiter = current(user);
        InterviewService.Result result = interviewService.cancel(id, recruiter.getCompany().getId());
        redirectAttributes.addFlashAttribute(result.ok() ? "success" : "error",
                result.ok() ? "Interview cancelled and the student was told" : result.error());
        return "redirect:/recruiter/jobs/" + jobId;
    }

    private String interviewForm(Model model, Recruiter recruiter, Application app, InterviewForm form) {
        model.addAttribute("recruiter", recruiter);
        model.addAttribute("app", app);
        model.addAttribute("form", form != null ? form : InterviewForm.defaultsFor(app));
        model.addAttribute("rounds", InterviewService.ROUNDS);
        model.addAttribute("modes", com.placement.portal.entity.Interview.Mode.values());
        model.addAttribute("existing", interviewService.byApplication(List.of(app)).getOrDefault(app.getId(), List.of()));
        model.addAttribute("formAction", "/recruiter/applications/" + app.getId() + "/interviews");
        model.addAttribute("backUrl", "/recruiter/jobs/" + app.getJob().getId());
        return "recruiter/interview-form";
    }

    @GetMapping("/applications/{id}/resume")
    public ResponseEntity<Resource> resume(@PathVariable Long id, @AuthenticationPrincipal PortalUser user) {
        Application application = owned(id, current(user));
        return resumeService.load(application.getStudent())
                .map(file -> ResumeResponses.pdf(file, resumeService.downloadName(application.getStudent())))
                .orElse(ResponseEntity.notFound().build());
    }

    private Recruiter current(PortalUser user) {
        return recruiterService.activeAccount(user.getId()).orElseThrow(AccountSwitchedOff::new);
    }

    // Thrown when the admin switched the account off (or deleted it) while it was signed in
    static class AccountSwitchedOff extends RuntimeException {
    }

    // Sign the recruiter out (only the recruiter login; a student or admin login in the same
    // browser stays) and explain why on the login page
    @ExceptionHandler(AccountSwitchedOff.class)
    public String switchedOff(HttpSession session) {
        session.removeAttribute("SPRING_SECURITY_CONTEXT_RECRUITER");
        return "redirect:/recruiter/login?disabled";
    }

    // The application, only if it is for one of this recruiter's company's jobs
    private Application owned(Long applicationId, Recruiter recruiter) {
        return applicationService.findById(applicationId)
                .filter(a -> a.getJob().getCompany().getId().equals(recruiter.getCompany().getId()))
                .orElseThrow(() -> new AccessDeniedException("Not your company's application"));
    }
}
