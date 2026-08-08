package com.placement.portal.controller;

import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.JobService;
import com.placement.portal.service.StudentService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/student/jobs")
public class JobController {

    private final JobService jobService;
    private final StudentService studentService;
    private final ApplicationService applicationService;

    public JobController(JobService jobService,
            StudentService studentService,
            ApplicationService applicationService) {
        this.jobService = jobService;
        this.studentService = studentService;
        this.applicationService = applicationService;
    }

    // List all active jobs for students
    @GetMapping
    public String listJobs(HttpSession session, Model model) {
        Long studentId = (Long) session.getAttribute("studentId");
        if (studentId == null) {
            return "redirect:/student/login";
        }
        model.addAttribute("jobs", jobService.findActiveJobs());
        return "student/jobs";
    }

    // View job details
    @GetMapping("/{id}")
    public String jobDetails(@PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        Long studentId = (Long) session.getAttribute("studentId");
        if (studentId == null) {
            return "redirect:/student/login";
        }

        Optional<Job> jobOpt = jobService.findById(id);
        if (jobOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Job not found");
            return "redirect:/student/jobs";
        }

        Optional<Student> studentOpt = studentService.findById(studentId);
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }

        Job job = jobOpt.get();
        Student student = studentOpt.get();
        boolean alreadyApplied = applicationService.hasApplied(student, job);

        model.addAttribute("job", job);
        model.addAttribute("student", student);
        model.addAttribute("alreadyApplied", alreadyApplied);

        return "student/job-details";
    }
}