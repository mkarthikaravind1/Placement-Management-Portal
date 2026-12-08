package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Job;
import com.placement.portal.entity.Student;
import com.placement.portal.security.PortalUser;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.EligibilityService;
import com.placement.portal.service.InterviewService;
import com.placement.portal.service.PolicyService;
import com.placement.portal.service.ResumeService;
import com.placement.portal.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;
import java.util.OptionalDouble;

// Login and logout POSTs are handled by Spring Security (security/SecurityConfig);
// this controller only shows the login page.
@Controller
@RequestMapping("/student")
public class StudentController {

    private final StudentService studentService;
    private final ApplicationService applicationService;
    private final EligibilityService eligibilityService;
    private final PolicyService policyService;
    private final ResumeService resumeService;
    private final InterviewService interviewService;

    public StudentController(StudentService studentService,
            ApplicationService applicationService,
            EligibilityService eligibilityService,
            PolicyService policyService,
            ResumeService resumeService,
            InterviewService interviewService) {
        this.interviewService = interviewService;
        this.resumeService = resumeService;
        this.studentService = studentService;
        this.applicationService = applicationService;
        this.eligibilityService = eligibilityService;
        this.policyService = policyService;
    }

    // Never let a form set the primary key: a POST with "id=1" would otherwise
    // turn a registration into an overwrite of another student's account.
    @InitBinder("student")
    public void initBinder(WebDataBinder binder) {
        // the resume fields are set only by the upload, never by a form
        binder.setDisallowedFields("id", "resumeFile", "resumeOriginalName", "resumeUploadedAt");
    }

    // --- Login ---

    @GetMapping("/login")
    public String loginPage() {
        return "student/login";
    }

    // --- Register ---

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("student", new Student());
        return "student/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("student") Student student,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors() || student.getBatchYear() == null) {
            String errors = ValidationMessages.join(result);
            if (student.getBatchYear() == null && result.getFieldError("batchYear") == null) {
                errors = (errors.isEmpty() ? "" : errors + ". ") + "Batch (graduation) year is required";
            }
            model.addAttribute("error", errors);
            return "student/register";
        }
        String outcome = studentService.register(student);
        if (outcome.equals("success")) {
            redirectAttributes.addFlashAttribute("success",
                    "Registration successful! Please login.");
            return "redirect:/student/login";
        }
        model.addAttribute("error", outcome);
        return "student/register";
    }

    // --- Dashboard ---

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal PortalUser user, Model model) {
        Optional<Student> studentOpt = studentService.findById(user.getId());
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        Student student = studentOpt.get();

        model.addAttribute("student", student);
        model.addAttribute("totalApplications", applicationService.countByStudent(student));
        model.addAttribute("inProgress", applicationService.findByStudentWithDetails(student).stream()
                .filter(a -> !a.getStatus().isFinal()).count());
        model.addAttribute("selected",
                applicationService.countByStudentAndStatus(student, Application.Status.SELECTED));

        // Placement status banner (one-offer policy)
        OptionalDouble bestOffer = eligibilityService.bestOfferLpa(student);
        model.addAttribute("placed", bestOffer.isPresent());
        model.addAttribute("bestOffer", bestOffer.isPresent() ? Job.formatLpa(bestOffer.getAsDouble()) : null);
        model.addAttribute("policy", policyService.get());
        model.addAttribute("upcomingInterviews", interviewService.upcomingForStudent(student.getId()));
        return "student/dashboard";
    }

    // --- Profile ---

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal PortalUser user, Model model) {
        Optional<Student> studentOpt = studentService.findById(user.getId());
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        model.addAttribute("student", studentOpt.get());
        return "student/profile";
    }

    @GetMapping("/profile/edit")
    public String editProfilePage(@AuthenticationPrincipal PortalUser user, Model model) {
        Optional<Student> studentOpt = studentService.findById(user.getId());
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        model.addAttribute("student", studentOpt.get());
        return "student/edit-profile";
    }

    // CGPA, backlogs and batch are not accepted here on purpose - only the admin may change them.
    @PostMapping("/profile/edit")
    public String editProfile(@RequestParam String name,
            @RequestParam String phone,
            @RequestParam String department,
            @RequestParam(required = false) String skills,
            @AuthenticationPrincipal PortalUser user,
            RedirectAttributes redirectAttributes) {
        String result = studentService.updateProfile(user.getId(), name, phone, department, skills);
        if (result.equals("success")) {
            redirectAttributes.addFlashAttribute("success",
                    "Profile updated successfully");
            return "redirect:/student/profile";
        }
        redirectAttributes.addFlashAttribute("error", result);
        return "redirect:/student/profile/edit";
    }

    // --- Resume ---

    @PostMapping("/resume")
    public String uploadResume(@RequestParam("resume") MultipartFile file,
            @AuthenticationPrincipal PortalUser user,
            RedirectAttributes redirectAttributes) {
        ResumeService.UploadResult result = resumeService.upload(user.getId(), file);
        if (!result.ok()) {
            redirectAttributes.addFlashAttribute("error", result.error());
        } else if (result.newSkills().isEmpty()) {
            redirectAttributes.addFlashAttribute("success", result.detectedSkills().isEmpty()
                    ? "Resume uploaded. No known skills were found in it - add your skills with Edit Profile"
                    : "Resume uploaded. Skills found: " + String.join(", ", result.detectedSkills()));
        } else {
            redirectAttributes.addFlashAttribute("success",
                    "Resume uploaded. Added these skills from it: " + String.join(", ", result.newSkills()));
        }
        return "redirect:/student/profile";
    }

    @GetMapping("/resume")
    public ResponseEntity<Resource> downloadResume(@AuthenticationPrincipal PortalUser user) {
        return studentService.findById(user.getId())
                .flatMap(student -> resumeService.load(student)
                        .map(file -> ResumeResponses.pdf(file, resumeService.downloadName(student))))
                .orElse(ResponseEntity.notFound().build());
    }
}
