package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Student;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.StudentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/student")
public class StudentController {

    private final StudentService studentService;
    private final ApplicationService applicationService;

    public StudentController(StudentService studentService,
            ApplicationService applicationService) {
        this.studentService = studentService;
        this.applicationService = applicationService;
    }

    // Never let a form set the primary key: a POST with "id=1" would otherwise
    // turn a registration into an overwrite of another student's account.
    @InitBinder("student")
    public void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("id");
    }

    // --- Login ---

    @GetMapping("/login")
    public String loginPage() {
        return "student/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email,
            @RequestParam String password,
            HttpServletRequest request,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Optional<Student> studentOpt = studentService.login(email.trim(), password);
        if (studentOpt.isPresent()) {
            // Issue a new session id after login (prevents session fixation)
            request.changeSessionId();
            session.setAttribute("studentId", studentOpt.get().getId());
            session.setAttribute("studentName", studentOpt.get().getName());
            return "redirect:/student/dashboard";
        }
        redirectAttributes.addFlashAttribute("error", "Invalid email or password");
        return "redirect:/student/login";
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
        if (result.hasErrors()) {
            model.addAttribute("error", ValidationMessages.join(result));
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
    public String dashboard(HttpSession session, Model model) {
        Long studentId = (Long) session.getAttribute("studentId");
        if (studentId == null) {
            return "redirect:/student/login";
        }
        Optional<Student> studentOpt = studentService.findById(studentId);
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        Student student = studentOpt.get();

        long totalApplications = applicationService.countByStudent(student);
        long shortlisted = applicationService.countByStudentAndStatus(
                student, Application.Status.SHORTLISTED);
        long selected = applicationService.countByStudentAndStatus(
                student, Application.Status.SELECTED);

        model.addAttribute("student", student);
        model.addAttribute("totalApplications", totalApplications);
        model.addAttribute("shortlisted", shortlisted);
        model.addAttribute("selected", selected);

        return "student/dashboard";
    }

    // --- Profile ---

    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        Long studentId = (Long) session.getAttribute("studentId");
        if (studentId == null) {
            return "redirect:/student/login";
        }
        Optional<Student> studentOpt = studentService.findById(studentId);
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        model.addAttribute("student", studentOpt.get());
        return "student/profile";
    }

    @GetMapping("/profile/edit")
    public String editProfilePage(HttpSession session, Model model) {
        Long studentId = (Long) session.getAttribute("studentId");
        if (studentId == null) {
            return "redirect:/student/login";
        }
        Optional<Student> studentOpt = studentService.findById(studentId);
        if (studentOpt.isEmpty()) {
            return "redirect:/student/login";
        }
        model.addAttribute("student", studentOpt.get());
        return "student/edit-profile";
    }

    // CGPA is not accepted here on purpose - only the admin may change it.
    @PostMapping("/profile/edit")
    public String editProfile(@RequestParam String name,
            @RequestParam String phone,
            @RequestParam String department,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Long studentId = (Long) session.getAttribute("studentId");
        if (studentId == null) {
            return "redirect:/student/login";
        }
        String result = studentService.updateProfile(studentId, name, phone, department);
        if (result.equals("success")) {
            session.setAttribute("studentName", name.trim());
            redirectAttributes.addFlashAttribute("success",
                    "Profile updated successfully");
            return "redirect:/student/profile";
        }
        redirectAttributes.addFlashAttribute("error", result);
        return "redirect:/student/profile/edit";
    }

    // --- Logout ---

    // Only remove the student's own attributes, so an admin logged in
    // in the same browser is not logged out as well.
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.removeAttribute("studentId");
        session.removeAttribute("studentName");
        return "redirect:/";
    }
}
