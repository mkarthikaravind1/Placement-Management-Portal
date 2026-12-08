package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.security.PortalUser;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.JobService;
import com.placement.portal.service.StudentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/student/applications")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final StudentService studentService;
    private final JobService jobService;

    public ApplicationController(ApplicationService applicationService,
            StudentService studentService,
            JobService jobService) {
        this.applicationService = applicationService;
        this.studentService = studentService;
        this.jobService = jobService;
    }

    // The student's own applications, each with its stage-by-stage timeline
    @GetMapping
    public String myApplications(@AuthenticationPrincipal PortalUser user, Model model) {
        Optional<Student> studentOpt = studentService.findById(user.getId());
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        List<Application> applications = applicationService.findByStudentWithDetails(studentOpt.get());
        model.addAttribute("applications", applications);
        var timelines = applicationService.timelines(applications);
        model.addAttribute("timelines", timelines);
        model.addAttribute("reached", applicationService.furthestSteps(applications, timelines));
        return "student/applications";
    }

    // Apply for a job
    @PostMapping("/apply/{jobId}")
    public String applyForJob(@PathVariable Long jobId,
            @AuthenticationPrincipal PortalUser user,
            RedirectAttributes redirectAttributes) {
        Optional<Student> studentOpt = studentService.findById(user.getId());
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        Optional<Job> jobOpt = jobService.findById(jobId);
        if (jobOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Job not found");
            return "redirect:/student/jobs";
        }

        String result = applicationService.apply(studentOpt.get(), jobOpt.get());

        if (result.equals("success")) {
            redirectAttributes.addFlashAttribute("success",
                    "Application submitted successfully!");
        } else {
            redirectAttributes.addFlashAttribute("error", result);
        }
        return "redirect:/student/jobs/" + jobId;
    }
}
