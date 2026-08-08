package com.placement.portal.controller;

import com.placement.portal.entity.Admin;
import com.placement.portal.entity.Application;
import com.placement.portal.entity.Company;
import com.placement.portal.entity.Job;
import com.placement.portal.service.AdminService;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.CompanyService;
import com.placement.portal.service.JobService;
import com.placement.portal.service.StudentService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;
    private final StudentService studentService;
    private final CompanyService companyService;
    private final JobService jobService;
    private final ApplicationService applicationService;

    public AdminController(AdminService adminService,
            StudentService studentService,
            CompanyService companyService,
            JobService jobService,
            ApplicationService applicationService) {
        this.adminService = adminService;
        this.studentService = studentService;
        this.companyService = companyService;
        this.jobService = jobService;
        this.applicationService = applicationService;
    }

    // Helper: check if admin is logged in
    private boolean isAdminLoggedIn(HttpSession session) {
        return session.getAttribute("adminId") != null;
    }

    // --- Login ---

    @GetMapping("/login")
    public String loginPage() {
        return "admin/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String email,
            @RequestParam String password,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Optional<Admin> adminOpt = adminService.login(email, password);
        if (adminOpt.isPresent()) {
            session.setAttribute("adminId", adminOpt.get().getId());
            session.setAttribute("adminName", adminOpt.get().getName());
            return "redirect:/admin/dashboard";
        }
        redirectAttributes.addFlashAttribute("error", "Invalid email or password");
        return "redirect:/admin/login";
    }

    // --- Logout ---

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    // --- Dashboard ---

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        model.addAttribute("adminName", session.getAttribute("adminName"));
        model.addAttribute("totalStudents", studentService.findAll().size());
        model.addAttribute("totalCompanies", companyService.findAll().size());
        model.addAttribute("totalJobs", jobService.findAll().size());
        model.addAttribute("totalApplications", applicationService.findAll().size());
        return "admin/dashboard";
    }

    // --- Students ---

    @GetMapping("/students")
    public String students(HttpSession session, Model model) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        model.addAttribute("students", studentService.findAll());
        return "admin/students";
    }

    // --- Companies ---

    @GetMapping("/companies")
    public String companies(HttpSession session, Model model) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        model.addAttribute("companies", companyService.findAll());
        return "admin/companies";
    }

    @GetMapping("/companies/new")
    public String newCompanyPage(HttpSession session, Model model) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        model.addAttribute("company", new Company());
        model.addAttribute("formAction", "/admin/companies/save");
        model.addAttribute("pageTitle", "Add Company");
        return "admin/company-form";
    }

    @PostMapping("/companies/save")
    public String saveCompany(@RequestParam String name,
            @RequestParam String email,
            @RequestParam String location,
            @RequestParam String description,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        Company company = new Company(name, email, location, description);
        companyService.save(company);
        redirectAttributes.addFlashAttribute("success", "Company added successfully");
        return "redirect:/admin/companies";
    }

    @GetMapping("/companies/edit/{id}")
    public String editCompanyPage(@PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        Optional<Company> companyOpt = companyService.findById(id);
        if (companyOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Company not found");
            return "redirect:/admin/companies";
        }
        model.addAttribute("company", companyOpt.get());
        model.addAttribute("formAction", "/admin/companies/update/" + id);
        model.addAttribute("pageTitle", "Edit Company");
        return "admin/company-form";
    }

    @PostMapping("/companies/update/{id}")
    public String updateCompany(@PathVariable Long id,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String location,
            @RequestParam String description,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        Optional<Company> companyOpt = companyService.findById(id);
        if (companyOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Company not found");
            return "redirect:/admin/companies";
        }
        Company company = companyOpt.get();
        company.setName(name);
        company.setEmail(email);
        company.setLocation(location);
        company.setDescription(description);
        companyService.save(company);
        redirectAttributes.addFlashAttribute("success", "Company updated successfully");
        return "redirect:/admin/companies";
    }

    @GetMapping("/companies/delete/{id}")
    public String deleteCompany(@PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        companyService.deleteById(id);
        redirectAttributes.addFlashAttribute("success", "Company deleted successfully");
        return "redirect:/admin/companies";
    }

    // --- Jobs ---

    @GetMapping("/jobs")
    public String jobs(HttpSession session, Model model) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        model.addAttribute("jobs", jobService.findAll());
        return "admin/jobs";
    }

    @GetMapping("/jobs/new")
    public String newJobPage(HttpSession session, Model model) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        model.addAttribute("job", new Job());
        model.addAttribute("companies", companyService.findAll());
        model.addAttribute("formAction", "/admin/jobs/save");
        model.addAttribute("pageTitle", "Add Job");
        return "admin/job-form";
    }

    @PostMapping("/jobs/save")
    public String saveJob(@RequestParam String jobTitle,
            @RequestParam String description,
            @RequestParam String location,
            @RequestParam String salary,
            @RequestParam Double minimumCgpa,
            @RequestParam String deadline,
            @RequestParam Long companyId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        Optional<Company> companyOpt = companyService.findById(companyId);
        if (companyOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Selected company not found");
            return "redirect:/admin/jobs/new";
        }
        Job job = new Job(jobTitle, description, location, salary,
                minimumCgpa, java.time.LocalDate.parse(deadline), companyOpt.get());
        jobService.save(job);
        redirectAttributes.addFlashAttribute("success", "Job added successfully");
        return "redirect:/admin/jobs";
    }

    @GetMapping("/jobs/edit/{id}")
    public String editJobPage(@PathVariable Long id,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        Optional<Job> jobOpt = jobService.findById(id);
        if (jobOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Job not found");
            return "redirect:/admin/jobs";
        }
        model.addAttribute("job", jobOpt.get());
        model.addAttribute("companies", companyService.findAll());
        model.addAttribute("formAction", "/admin/jobs/update/" + id);
        model.addAttribute("pageTitle", "Edit Job");
        return "admin/job-form";
    }

    @PostMapping("/jobs/update/{id}")
    public String updateJob(@PathVariable Long id,
            @RequestParam String jobTitle,
            @RequestParam String description,
            @RequestParam String location,
            @RequestParam String salary,
            @RequestParam Double minimumCgpa,
            @RequestParam String deadline,
            @RequestParam Long companyId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        Optional<Job> jobOpt = jobService.findById(id);
        if (jobOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Job not found");
            return "redirect:/admin/jobs";
        }
        Optional<Company> companyOpt = companyService.findById(companyId);
        if (companyOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Selected company not found");
            return "redirect:/admin/jobs/edit/" + id;
        }
        Job job = jobOpt.get();
        job.setJobTitle(jobTitle);
        job.setDescription(description);
        job.setLocation(location);
        job.setSalary(salary);
        job.setMinimumCgpa(minimumCgpa);
        job.setDeadline(java.time.LocalDate.parse(deadline));
        job.setCompany(companyOpt.get());
        jobService.save(job);
        redirectAttributes.addFlashAttribute("success", "Job updated successfully");
        return "redirect:/admin/jobs";
    }

    @GetMapping("/jobs/delete/{id}")
    public String deleteJob(@PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        jobService.deleteById(id);
        redirectAttributes.addFlashAttribute("success", "Job deleted successfully");
        return "redirect:/admin/jobs";
    }

    // --- Applications ---

    @GetMapping("/applications")
    public String applications(HttpSession session, Model model) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        model.addAttribute("applications", applicationService.findAll());
        model.addAttribute("statuses", Application.Status.values());
        return "admin/applications";
    }

    @PostMapping("/applications/update-status/{id}")
    public String updateApplicationStatus(@PathVariable Long id,
            @RequestParam String status,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        Application.Status newStatus = Application.Status.valueOf(status);
        String result = applicationService.updateStatus(id, newStatus);
        if (result.equals("success")) {
            redirectAttributes.addFlashAttribute("success",
                    "Application status updated successfully");
        } else {
            redirectAttributes.addFlashAttribute("error", result);
        }
        return "redirect:/admin/applications";
    }
}