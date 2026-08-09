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

    // View student's own applications
    @GetMapping
    public String myApplications(HttpSession session, Model model) {
        Long studentId = (Long) session.getAttribute("studentId");
        if (studentId == null) {
            return "redirect:/student/login";
        }
        Optional<Student> studentOpt = studentService.findById(studentId);
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        Student student = studentOpt.get();
        // NEW — call the eager-loading version
        model.addAttribute("applications", applicationService.findByStudentWithDetails(student));
        return "student/applications";
    }

    // Apply for a job
    @PostMapping("/apply/{jobId}")
    public String applyForJob(@PathVariable Long jobId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Long studentId = (Long) session.getAttribute("studentId");
        if (studentId == null) {
            return "redirect:/student/login";
        }
        Optional<Student> studentOpt = studentService.findById(studentId);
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