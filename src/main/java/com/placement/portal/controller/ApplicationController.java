package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.security.PortalUser;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.IcsCalendar;
import com.placement.portal.service.InterviewService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
    private final InterviewService interviewService;

    public ApplicationController(ApplicationService applicationService,
            StudentService studentService,
            JobService jobService,
            InterviewService interviewService) {
        this.interviewService = interviewService;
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
        model.addAttribute("interviews", interviewService.byApplication(applications));
        return "student/applications";
    }

    // Pull out of an application that is still in progress
    @PostMapping("/{id}/withdraw")
    public String withdraw(@PathVariable Long id, @RequestParam(required = false) String reason,
            @AuthenticationPrincipal PortalUser user, RedirectAttributes redirectAttributes) {
        Optional<Student> studentOpt = studentService.findById(user.getId());
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        String result = applicationService.withdraw(studentOpt.get(), id, reason);
        if (result.equals("success")) {
            redirectAttributes.addFlashAttribute("success", "Application withdrawn");
        } else {
            redirectAttributes.addFlashAttribute("error", result);
        }
        return "redirect:/student/applications";
    }

    // Calendar file for one of the student's own interviews
    @GetMapping("/interviews/{id}/calendar.ics")
    public ResponseEntity<byte[]> calendar(@PathVariable Long id, @AuthenticationPrincipal PortalUser user) {
        return interviewService.findForStudent(id, user.getId())
                .map(interview -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType("text/calendar; charset=UTF-8"))
                        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                                .filename(IcsCalendar.fileName(interview)).build().toString())
                        .body(interviewService.ics(interview)))
                .orElse(ResponseEntity.notFound().build());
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
