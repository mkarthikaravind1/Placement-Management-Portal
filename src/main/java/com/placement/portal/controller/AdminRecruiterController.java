package com.placement.portal.controller;

import com.placement.portal.entity.Company;
import com.placement.portal.service.CompanyService;
import com.placement.portal.service.RecruiterService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

// Admin: manage the recruiter accounts of one company
@Controller
@RequestMapping("/admin/companies/{companyId}/recruiters")
public class AdminRecruiterController {

    private final CompanyService companyService;
    private final RecruiterService recruiterService;
    private final com.placement.portal.service.AuditService auditService;

    public AdminRecruiterController(CompanyService companyService, RecruiterService recruiterService,
            com.placement.portal.service.AuditService auditService) {
        this.auditService = auditService;
        this.companyService = companyService;
        this.recruiterService = recruiterService;
    }

    @GetMapping
    public String list(@PathVariable Long companyId, Model model, RedirectAttributes redirectAttributes) {
        Optional<Company> company = companyService.findById(companyId);
        if (company.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Company not found");
            return "redirect:/admin/companies";
        }
        model.addAttribute("company", company.get());
        model.addAttribute("recruiters", recruiterService.findByCompany(companyId));
        return "admin/recruiters";
    }

    @PostMapping
    public String add(@PathVariable Long companyId, @RequestParam String name, @RequestParam String email,
            RedirectAttributes redirectAttributes) {
        RecruiterService.Result result = recruiterService.create(companyId, name, email);
        if (result.ok()) {
            auditService.record("RECRUITER_CREATED", email + " for company #" + companyId);
            redirectAttributes.addFlashAttribute("success", "Recruiter account created and the sign-in details "
                    + "were emailed to " + email.trim() + ".");
            redirectAttributes.addFlashAttribute("temporaryPassword", result.temporaryPassword());
        } else {
            redirectAttributes.addFlashAttribute("error", result.error());
        }
        return "redirect:/admin/companies/" + companyId + "/recruiters";
    }

    @PostMapping("/{id}/reset-password")
    public String resetPassword(@PathVariable Long companyId, @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        if (!belongs(companyId, id)) {
            return notFound(companyId, redirectAttributes);
        }
        RecruiterService.Result result = recruiterService.resetPassword(id);
        auditService.record("RECRUITER_PASSWORD_RESET", "Recruiter #" + id);
        redirectAttributes.addFlashAttribute("success", "A new temporary password was emailed to the recruiter.");
        redirectAttributes.addFlashAttribute("temporaryPassword", result.temporaryPassword());
        return "redirect:/admin/companies/" + companyId + "/recruiters";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long companyId, @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        if (!belongs(companyId, id)) {
            return notFound(companyId, redirectAttributes);
        }
        boolean active = recruiterService.toggleActive(id).orElse(false);
        auditService.record(active ? "RECRUITER_ENABLED" : "RECRUITER_DISABLED", "Recruiter #" + id);
        redirectAttributes.addFlashAttribute("success", active ? "Account switched on" : "Account switched off");
        return "redirect:/admin/companies/" + companyId + "/recruiters";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long companyId, @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        if (!belongs(companyId, id)) {
            return notFound(companyId, redirectAttributes);
        }
        recruiterService.delete(id);
        auditService.record("RECRUITER_DELETED", "Recruiter #" + id);
        redirectAttributes.addFlashAttribute("success", "Recruiter account deleted");
        return "redirect:/admin/companies/" + companyId + "/recruiters";
    }

    private boolean belongs(Long companyId, Long recruiterId) {
        return recruiterService.findById(recruiterId)
                .map(r -> r.getCompany().getId().equals(companyId))
                .orElse(false);
    }

    private static String notFound(Long companyId, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", "Recruiter not found");
        return "redirect:/admin/companies/" + companyId + "/recruiters";
    }
}
