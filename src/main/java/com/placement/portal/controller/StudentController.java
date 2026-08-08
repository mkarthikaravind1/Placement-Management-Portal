package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Student;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.StudentService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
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

    // --- Login ---

    @GetMapping("/login")
    public String loginPage() {
        return "student/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email,
            @RequestParam String password,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Optional<Student> studentOpt = studentService.login(email, password);
        if (studentOpt.isPresent()) {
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
    public String register(@RequestParam String rollNumber,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String phone,
            @RequestParam String department,
            @RequestParam Double cgpa,
            RedirectAttributes redirectAttributes) {
        Student student = new Student(rollNumber, name, email, password,
                phone, department, cgpa);
        String result = studentService.register(student);
        if (result.equals("success")) {
            redirectAttributes.addFlashAttribute("success",
                    "Registration successful! Please login.");
            return "redirect:/student/login";
        }
        redirectAttributes.addFlashAttribute("error", result);
        return "redirect:/student/register";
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

    @PostMapping("/profile/edit")
    public String editProfile(@RequestParam String name,
            @RequestParam String phone,
            @RequestParam String department,
            @RequestParam Double cgpa,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Long studentId = (Long) session.getAttribute("studentId");
        if (studentId == null) {
            return "redirect:/student/login";
        }
        String result = studentService.updateProfile(studentId, name, phone,
                department, cgpa);
        if (result.equals("success")) {
            session.setAttribute("studentName", name);
            redirectAttributes.addFlashAttribute("success",
                    "Profile updated successfully");
            return "redirect:/student/profile";
        }
        redirectAttributes.addFlashAttribute("error", result);
        return "redirect:/student/profile/edit";
    }

    // --- Logout ---

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}