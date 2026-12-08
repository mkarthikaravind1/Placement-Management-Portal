package com.placement.portal.controller;

import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.security.PortalUser;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.EligibilityService;
import com.placement.portal.service.SkillService;
import com.placement.portal.service.JobService;
import com.placement.portal.service.StudentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

@Controller
@RequestMapping("/student/jobs")
public class JobController {

    private final JobService jobService;
    private final StudentService studentService;
    private final ApplicationService applicationService;
    private final EligibilityService eligibilityService;
    private final SkillService skillService;

    public JobController(JobService jobService,
            StudentService studentService,
            ApplicationService applicationService,
            EligibilityService eligibilityService,
            SkillService skillService) {
        this.skillService = skillService;
        this.jobService = jobService;
        this.studentService = studentService;
        this.applicationService = applicationService;
        this.eligibilityService = eligibilityService;
    }

    static final int JOBS_PER_PAGE = 9;
    static final List<String> SORTS = List.of("deadline", "package", "match", "newest");

    // List open jobs, each marked eligible / not eligible for this student,
    // with search, "eligible for me", minimum package, sorting and pages
    @GetMapping
    public String listJobs(@AuthenticationPrincipal PortalUser user,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean eligible,
            @RequestParam(required = false) Double minPackage,
            @RequestParam(defaultValue = "deadline") String sort,
            @RequestParam(defaultValue = "1") int page,
            Model model) {
        Optional<Student> studentOpt = studentService.findById(user.getId());
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        Student student = studentOpt.get();
        List<Job> open = jobService.findActiveJobs();
        EligibilityService.EligibilityContext eligibility = eligibilityService.contextFor(student);
        Map<Long, List<String>> reasons = new HashMap<>();
        Map<Long, SkillService.Match> matches = new HashMap<>();
        for (Job job : open) {
            reasons.put(job.getId(), eligibility.check(job));
            matches.put(job.getId(), skillService.match(student, job));
        }

        String text = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String order = SORTS.contains(sort) ? sort : "deadline";
        Comparator<Job> byDeadline = Comparator.comparing(Job::getDeadline, Comparator.nullsLast(Comparator.naturalOrder()));
        Comparator<Job> comparator = switch (order) {
            case "package" -> Comparator.comparing((Job j) -> j.getPackageLpa() == null ? 0 : j.getPackageLpa()).reversed()
                    .thenComparing(byDeadline);
            case "match" -> Comparator.comparing((Job j) -> matches.get(j.getId()) == null ? -1 : matches.get(j.getId()).percent())
                    .reversed().thenComparing(byDeadline);
            case "newest" -> Comparator.comparing(Job::getId).reversed();
            default -> byDeadline;
        };
        List<Job> shown = open.stream()
                .filter(j -> !eligible || reasons.get(j.getId()).isEmpty())
                .filter(j -> minPackage == null || (j.getPackageLpa() != null && j.getPackageLpa() >= minPackage))
                .filter(j -> text.isEmpty() || Stream.of(j.getJobTitle(), j.getCompany().getName(), j.getLocation(),
                        j.getRequiredSkills()).anyMatch(f -> f != null && f.toLowerCase(Locale.ROOT).contains(text)))
                .sorted(comparator)
                .toList();
        Paged<Job> paged = Paged.of(shown, page, JOBS_PER_PAGE, "/student/jobs",
                Paged.params("q", q, "eligible", eligible ? "true" : null, "minPackage", minPackage, "sort", order));

        model.addAttribute("matches", matches);
        model.addAttribute("jobs", paged.items());
        model.addAttribute("paged", paged);
        model.addAttribute("openCount", open.size());
        model.addAttribute("eligibleCount", open.stream().filter(j -> reasons.get(j.getId()).isEmpty()).count());
        model.addAttribute("reasons", reasons);
        model.addAttribute("q", q);
        model.addAttribute("eligible", eligible);
        model.addAttribute("minPackage", minPackage);
        model.addAttribute("sort", order);
        return "student/jobs";
    }

    // View job details with the full eligibility checklist
    @GetMapping("/{id}")
    public String jobDetails(@PathVariable Long id,
            @AuthenticationPrincipal PortalUser user,
            Model model,
            RedirectAttributes redirectAttributes) {
        Optional<Job> jobOpt = jobService.findById(id);
        if (jobOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Job not found");
            return "redirect:/student/jobs";
        }
        Optional<Student> studentOpt = studentService.findById(user.getId());
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }

        Job job = jobOpt.get();
        Student student = studentOpt.get();
        model.addAttribute("job", job);
        model.addAttribute("student", student);
        model.addAttribute("alreadyApplied", applicationService.hasApplied(student, job));
        model.addAttribute("reasons", eligibilityService.check(student, job));
        model.addAttribute("match", skillService.match(student, job));
        return "student/job-details";
    }
}
