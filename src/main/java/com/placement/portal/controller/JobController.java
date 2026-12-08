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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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

    // List all open jobs, each marked eligible / not eligible for this student
    @GetMapping
    public String listJobs(@AuthenticationPrincipal PortalUser user, Model model) {
        Optional<Student> studentOpt = studentService.findById(user.getId());
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        List<Job> jobs = jobService.findActiveJobs();
        EligibilityService.EligibilityContext eligibility = eligibilityService.contextFor(studentOpt.get());
        Map<Long, List<String>> reasons = new HashMap<>();
        Map<Long, SkillService.Match> matches = new HashMap<>();
        for (Job job : jobs) {
            reasons.put(job.getId(), eligibility.check(job));
            matches.put(job.getId(), skillService.match(studentOpt.get(), job));
        }
        model.addAttribute("matches", matches);
        model.addAttribute("jobs", jobs);
        model.addAttribute("reasons", reasons);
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
