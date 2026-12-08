package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Company;
import com.placement.portal.entity.Job;
import com.placement.portal.service.ApplicationService;
import com.placement.portal.service.CompanyService;
import com.placement.portal.service.JobService;
import com.placement.portal.service.NotificationService;
import com.placement.portal.service.ReminderService;
import com.placement.portal.service.ResumeService;
import com.placement.portal.service.SkillService;
import com.placement.portal.service.StudentService;
import com.placement.portal.security.PortalUser;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

    static final int STUDENTS_PER_PAGE = 25;
    static final int APPLICATIONS_PER_PAGE = 20;

    private final StudentService studentService;
    private final CompanyService companyService;
    private final JobService jobService;
    private final ApplicationService applicationService;
    private final SkillService skillService;
    private final ResumeService resumeService;
    private final NotificationService notificationService;
    private final ReminderService reminderService;
    private final com.placement.portal.service.AuditService auditService;

    public AdminController(StudentService studentService,
            CompanyService companyService,
            JobService jobService,
            ApplicationService applicationService,
            SkillService skillService,
            ResumeService resumeService,
            NotificationService notificationService,
            ReminderService reminderService,
            com.placement.portal.service.AuditService auditService) {
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.reminderService = reminderService;
        this.skillService = skillService;
        this.resumeService = resumeService;
        this.studentService = studentService;
        this.companyService = companyService;
        this.jobService = jobService;
        this.applicationService = applicationService;
    }

    // Forms must never set the primary key or the company object directly:
    // the id comes from the URL and the company from the companyId dropdown.
    @InitBinder({ "company", "job" })
    public void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("id", "company", "salary", "reminderSentFor");
    }

    // Access to every /admin page (except the login page) is checked by Spring Security,
    // and the login / logout POSTs are handled there too (security/SecurityConfig).

    @GetMapping("/login")
    public String loginPage() {
        return "admin/login";
    }

    // --- Dashboard ---

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal PortalUser admin, Model model) {
        model.addAttribute("adminName", admin.getName());
        model.addAttribute("totalStudents", studentService.count());
        model.addAttribute("totalCompanies", companyService.count());
        model.addAttribute("totalJobs", jobService.count());
        model.addAttribute("totalApplications", applicationService.countAll());
        return "admin/dashboard";
    }

    // --- Students ---

    @GetMapping("/students")
    public String students(@RequestParam(required = false) String q,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Boolean placed,
            @RequestParam(defaultValue = "1") int page,
            Model model) {
        java.util.Set<Long> placedIds = applicationService.placedStudentIds();
        Paged<com.placement.portal.entity.Student> paged = Paged.of(studentService.search(q, department, placed, placedIds),
                page, STUDENTS_PER_PAGE, "/admin/students", Paged.params("q", q, "department", department, "placed", placed));
        model.addAttribute("students", paged.items());
        model.addAttribute("paged", paged);
        model.addAttribute("placedIds", placedIds);
        model.addAttribute("q", q);
        model.addAttribute("department", department);
        model.addAttribute("placed", placed);
        return "admin/students";
    }

    // Only the admin can change a student's academic details (CGPA, backlogs, batch year)
    // A student's resume (opens in the browser)
    @GetMapping("/students/{id}/resume")
    public ResponseEntity<Resource> studentResume(@PathVariable Long id) {
        return studentService.findById(id)
                .flatMap(student -> resumeService.load(student)
                        .map(file -> ResumeResponses.pdf(file, resumeService.downloadName(student))))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/students/{id}/academics")
    public String updateStudentAcademics(@PathVariable Long id,
            @RequestParam Double cgpa,
            @RequestParam Integer activeBacklogs,
            @RequestParam(required = false) Integer batchYear,
            RedirectAttributes redirectAttributes) {
        String result = studentService.updateAcademics(id, cgpa, activeBacklogs, batchYear);
        if (result.equals("success")) {
            auditService.record("STUDENT_ACADEMICS_UPDATED", "Student #" + id + ": CGPA " + cgpa + ", backlogs "
                    + activeBacklogs + ", batch " + batchYear);
            redirectAttributes.addFlashAttribute("success", "Academic details updated");
        } else {
            redirectAttributes.addFlashAttribute("error", result);
        }
        return "redirect:/admin/students";
    }

    // --- Companies ---

    @GetMapping("/companies")
    public String companies(Model model) {
        model.addAttribute("companies", companyService.findAll());
        return "admin/companies";
    }

    @GetMapping("/companies/new")
    public String newCompanyPage(Model model) {
        return companyForm(model, new Company(), "/admin/companies/save", "Add Company");
    }

    @PostMapping("/companies/save")
    public String saveCompany(@Valid @ModelAttribute("company") Company company,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("error", ValidationMessages.join(result));
            return companyForm(model, company, "/admin/companies/save", "Add Company");
        }
        companyService.save(company);
        auditService.record("COMPANY_CREATED", company.getName() + " (#" + company.getId() + ")");
        redirectAttributes.addFlashAttribute("success", "Company added successfully");
        return "redirect:/admin/companies";
    }

    @GetMapping("/companies/edit/{id}")
    public String editCompanyPage(@PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {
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
            Model model,
            RedirectAttributes redirectAttributes) {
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
        auditService.record("COMPANY_UPDATED", company.getName() + " (#" + company.getId() + ")");
        redirectAttributes.addFlashAttribute("success", "Company updated successfully");
        return "redirect:/admin/companies";
    }

    // POST (not GET) so a link, prefetch or crawler can never delete data
    @PostMapping("/companies/delete/{id}")
    public String deleteCompany(@PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        if (companyService.deleteById(id)) {
            auditService.record("COMPANY_DELETED", "Company #" + id + " with its jobs and applications");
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
    public String jobs(Model model) {
        model.addAttribute("jobs", jobService.findAll());
        return "admin/jobs";
    }

    @GetMapping("/jobs/new")
    public String newJobPage(Model model) {
        return jobForm(model, new Job(), "/admin/jobs/save", "Add Job");
    }

    @PostMapping("/jobs/save")
    public String saveJob(@Valid @ModelAttribute("job") Job job,
            BindingResult result,
            @RequestParam(required = false) Long companyId,
            Model model,
            RedirectAttributes redirectAttributes) {
        Optional<Company> companyOpt = companyId == null ? Optional.empty()
                : companyService.findById(companyId);
        companyOpt.ifPresent(job::setCompany);

        String error = jobErrors(result, companyOpt, job, true);
        if (error != null) {
            model.addAttribute("error", error);
            return jobForm(model, job, "/admin/jobs/save", "Add Job");
        }
        job.setRequiredSkills(tidySkills(job.getRequiredSkills()));
        jobService.save(job);
        int told = notificationService.newJobPosted(job);
        auditService.record("JOB_CREATED", job.getJobTitle() + " (#" + job.getId() + ")");
        redirectAttributes.addFlashAttribute("success", "Job added successfully. "
                + told + " eligible student(s) were emailed about it");
        return "redirect:/admin/jobs";
    }

    @GetMapping("/jobs/edit/{id}")
    public String editJobPage(@PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {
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
            Model model,
            RedirectAttributes redirectAttributes) {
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
        job.setPackageLpa(form.getPackageLpa());
        job.setEligibleDepartments(form.getEligibleDepartments());
        job.setMaxBacklogs(form.getMaxBacklogs());
        job.setEligibleBatchYear(form.getEligibleBatchYear());
        job.setMinimumCgpa(form.getMinimumCgpa());
        job.setDeadline(form.getDeadline());
        job.setRequiredSkills(tidySkills(form.getRequiredSkills()));
        job.setCompany(companyOpt.get());
        jobService.save(job);
        auditService.record("JOB_UPDATED", job.getJobTitle() + " (#" + job.getId() + ")");
        redirectAttributes.addFlashAttribute("success", "Job updated successfully");
        return "redirect:/admin/jobs";
    }

    // Runs the daily "applications close soon" reminder now (it also runs every morning)
    @PostMapping("/jobs/send-reminders")
    public String sendReminders(RedirectAttributes redirectAttributes) {
        int sent = reminderService.sendDeadlineReminders(LocalDate.now());
        auditService.record("REMINDERS_SENT", sent + " deadline reminder(s) sent by hand");
        redirectAttributes.addFlashAttribute("success", sent == 0
                ? "No reminders to send: no job closes soon, or every eligible student was already reminded"
                : sent + " deadline reminder email(s) sent");
        return "redirect:/admin/jobs";
    }

    // POST (not GET) so a link, prefetch or crawler can never delete data
    @PostMapping("/jobs/delete/{id}")
    public String deleteJob(@PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        if (jobService.deleteById(id)) {
            auditService.record("JOB_DELETED", "Job #" + id + " with its applications");
            redirectAttributes.addFlashAttribute("success",
                    "Job deleted successfully, along with its applications");
        } else {
            redirectAttributes.addFlashAttribute("error", "Job not found");
        }
        return "redirect:/admin/jobs";
    }

    private String tidySkills(String skills) {
        String tidy = skillService.normalise(skills);
        return tidy.isEmpty() ? null : tidy;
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
    public String applications(@RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false, defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "1") int page,
            Model model) {
        ApplicationService.Filter filter = applicationFilter(q, status, jobId, sort);
        Paged<Application> paged = Paged.of(applicationService.search(filter), page, APPLICATIONS_PER_PAGE,
                "/admin/applications", Paged.params("q", q, "status", filter.status(), "jobId", jobId, "sort", filter.sort()));
        model.addAttribute("applications", paged.items());
        model.addAttribute("paged", paged);
        model.addAttribute("filter", filter);
        model.addAttribute("statuses", Application.Status.values());
        model.addAttribute("sorts", ApplicationService.Filter.SORTS);
        model.addAttribute("jobs", jobService.findAll());
        // stages every selected application could be moved to (the bulk bar offers them all)
        model.addAttribute("bulkTargets", java.util.Arrays.stream(Application.Status.values())
                .filter(st -> st != Application.Status.APPLIED && st != Application.Status.WITHDRAWN).toList());
        return "admin/applications";
    }

    // Shared with the exports so a download matches what is on screen
    static ApplicationService.Filter applicationFilter(String q, String status, Long jobId, String sort) {
        Application.Status st = null;
        if (status != null && !status.isBlank()) {
            try {
                st = Application.Status.valueOf(status);
            } catch (IllegalArgumentException ignored) {
                // unknown value: no status filter
            }
        }
        String order = sort != null && ApplicationService.Filter.SORTS.contains(sort) ? sort : "newest";
        return new ApplicationService.Filter(q == null || q.isBlank() ? null : q.trim(), st, jobId, order);
    }

    // Move an application to another pipeline stage (forward only, or Rejected)
    @PostMapping("/applications/update-status/{id}")
    public String updateApplicationStatus(@PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String note,
            @RequestParam(required = false, defaultValue = "/admin/applications") String returnTo,
            @AuthenticationPrincipal PortalUser admin,
            RedirectAttributes redirectAttributes) {
        Application.Status newStatus;
        try {
            newStatus = Application.Status.valueOf(status);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", "Invalid status: " + status);
            return "redirect:/admin/applications";
        }
        String result = applicationService.changeStatus(id, newStatus, admin.getEmail(), note);
        if (result.equals("success")) {
            redirectAttributes.addFlashAttribute("success",
                    "Application moved to " + newStatus.getLabel());
        } else {
            redirectAttributes.addFlashAttribute("error", result);
        }
        // only ever redirect inside the admin area
        return "redirect:" + (returnTo.startsWith("/admin/") ? returnTo : "/admin/applications");
    }
}
