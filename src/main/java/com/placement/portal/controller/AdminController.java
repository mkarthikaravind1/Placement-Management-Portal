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
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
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

    // Forms must never set the primary key or the company object directly:
    // the id comes from the URL and the company from the companyId dropdown.
    @InitBinder({ "company", "job" })
    public void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("id", "company");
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
            HttpServletRequest request,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        Optional<Admin> adminOpt = adminService.login(email.trim(), password);
        if (adminOpt.isPresent()) {
            // Issue a new session id after login (prevents session fixation)
            request.changeSessionId();
            session.setAttribute("adminId", adminOpt.get().getId());
            session.setAttribute("adminName", adminOpt.get().getName());
            return "redirect:/admin/dashboard";
        }
        redirectAttributes.addFlashAttribute("error", "Invalid email or password");
        return "redirect:/admin/login";
    }

    // --- Logout ---

    // Only remove the admin's own attributes, so a student logged in
    // in the same browser is not logged out as well.
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.removeAttribute("adminId");
        session.removeAttribute("adminName");
        return "redirect:/";
    }

    // --- Dashboard ---

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        model.addAttribute("adminName", session.getAttribute("adminName"));
        model.addAttribute("totalStudents", studentService.count());
        model.addAttribute("totalCompanies", companyService.count());
        model.addAttribute("totalJobs", jobService.count());
        model.addAttribute("totalApplications", applicationService.countAll());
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

    // Only the admin can change a student's CGPA (students cannot edit it themselves)
    @PostMapping("/students/{id}/cgpa")
    public String updateStudentCgpa(@PathVariable Long id,
            @RequestParam Double cgpa,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        String result = studentService.updateCgpa(id, cgpa);
        if (result.equals("success")) {
            redirectAttributes.addFlashAttribute("success", "CGPA updated successfully");
        } else {
            redirectAttributes.addFlashAttribute("error", result);
        }
        return "redirect:/admin/students";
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
        return companyForm(model, new Company(), "/admin/companies/save", "Add Company");
    }

    @PostMapping("/companies/save")
    public String saveCompany(@Valid @ModelAttribute("company") Company company,
            BindingResult result,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        if (result.hasErrors()) {
            model.addAttribute("error", ValidationMessages.join(result));
            return companyForm(model, company, "/admin/companies/save", "Add Company");
        }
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
        return companyForm(model, companyOpt.get(), "/admin/companies/update/" + id, "Edit Company");
    }

    @PostMapping("/companies/update/{id}")
    public String updateCompany(@PathVariable Long id,
            @Valid @ModelAttribute("company") Company form,
            BindingResult result,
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
        if (result.hasErrors()) {
            model.addAttribute("error", ValidationMessages.join(result));
            return companyForm(model, form, "/admin/companies/update/" + id, "Edit Company");
        }
        Company company = companyOpt.get();
        company.setName(form.getName());
        company.setEmail(form.getEmail());
        company.setLocation(form.getLocation());
        company.setDescription(form.getDescription());
        companyService.save(company);
        redirectAttributes.addFlashAttribute("success", "Company updated successfully");
        return "redirect:/admin/companies";
    }

    // POST (not GET) so a link, prefetch or crawler can never delete data
    @PostMapping("/companies/delete/{id}")
    public String deleteCompany(@PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        if (companyService.deleteById(id)) {
            redirectAttributes.addFlashAttribute("success",
                    "Company deleted successfully, along with its jobs and applications");
        } else {
            redirectAttributes.addFlashAttribute("error", "Company not found");
        }
        return "redirect:/admin/companies";
    }

    private String companyForm(Model model, Company company, String formAction, String pageTitle) {
        model.addAttribute("company", company);
        model.addAttribute("formAction", formAction);
        model.addAttribute("pageTitle", pageTitle);
        return "admin/company-form";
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
        return jobForm(model, new Job(), "/admin/jobs/save", "Add Job");
    }

    @PostMapping("/jobs/save")
    public String saveJob(@Valid @ModelAttribute("job") Job job,
            BindingResult result,
            @RequestParam(required = false) Long companyId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        Optional<Company> companyOpt = companyId == null ? Optional.empty()
                : companyService.findById(companyId);
        companyOpt.ifPresent(job::setCompany);

        String error = jobErrors(result, companyOpt, job, true);
        if (error != null) {
            model.addAttribute("error", error);
            return jobForm(model, job, "/admin/jobs/save", "Add Job");
        }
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
        return jobForm(model, jobOpt.get(), "/admin/jobs/update/" + id, "Edit Job");
    }

    @PostMapping("/jobs/update/{id}")
    public String updateJob(@PathVariable Long id,
            @Valid @ModelAttribute("job") Job form,
            BindingResult result,
            @RequestParam(required = false) Long companyId,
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
        Optional<Company> companyOpt = companyId == null ? Optional.empty()
                : companyService.findById(companyId);
        companyOpt.ifPresent(form::setCompany);

        // An existing job may keep a past deadline (e.g. editing a closed job's description)
        String error = jobErrors(result, companyOpt, form, false);
        if (error != null) {
            model.addAttribute("error", error);
            return jobForm(model, form, "/admin/jobs/update/" + id, "Edit Job");
        }
        Job job = jobOpt.get();
        job.setJobTitle(form.getJobTitle());
        job.setDescription(form.getDescription());
        job.setLocation(form.getLocation());
        job.setSalary(form.getSalary());
        job.setMinimumCgpa(form.getMinimumCgpa());
        job.setDeadline(form.getDeadline());
        job.setCompany(companyOpt.get());
        jobService.save(job);
        redirectAttributes.addFlashAttribute("success", "Job updated successfully");
        return "redirect:/admin/jobs";
    }

    // POST (not GET) so a link, prefetch or crawler can never delete data
    @PostMapping("/jobs/delete/{id}")
    public String deleteJob(@PathVariable Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdminLoggedIn(session)) {
            return "redirect:/admin/login";
        }
        if (jobService.deleteById(id)) {
            redirectAttributes.addFlashAttribute("success",
                    "Job deleted successfully, along with its applications");
        } else {
            redirectAttributes.addFlashAttribute("error", "Job not found");
        }
        return "redirect:/admin/jobs";
    }

    // Returns a combined error message, or null if the job form is valid
    private String jobErrors(BindingResult result, Optional<Company> companyOpt,
            Job job, boolean isNew) {
        StringBuilder errors = new StringBuilder();
        if (result.hasErrors()) {
            errors.append(ValidationMessages.join(result));
        }
        if (companyOpt.isEmpty()) {
            append(errors, "Please select a valid company");
        }
        if (isNew && job.getDeadline() != null && job.getDeadline().isBefore(LocalDate.now())) {
            append(errors, "Deadline cannot be in the past");
        }
        return errors.isEmpty() ? null : errors.toString();
    }

    private static void append(StringBuilder errors, String message) {
        if (!errors.isEmpty()) {
            errors.append(". ");
        }
        errors.append(message);
    }

    private String jobForm(Model model, Job job, String formAction, String pageTitle) {
        model.addAttribute("job", job);
        model.addAttribute("companies", companyService.findAll());
        model.addAttribute("formAction", formAction);
        model.addAttribute("pageTitle", pageTitle);
        return "admin/job-form";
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
        Application.Status newStatus;
        try {
            newStatus = Application.Status.valueOf(status);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", "Invalid status: " + status);
            return "redirect:/admin/applications";
        }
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
