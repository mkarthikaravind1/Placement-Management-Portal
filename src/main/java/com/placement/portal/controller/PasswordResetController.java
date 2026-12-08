package com.placement.portal.controller;

import com.placement.portal.entity.PasswordResetCode.AccountType;
import com.placement.portal.service.PasswordResetService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// "Forgot password" for students (/student/...) and recruiters (/recruiter/...).
// Step 1: enter your email -> a 6-digit code is emailed. Step 2: enter the code and a new password.
// (Admins reset their password in the database.)
@Controller
public class PasswordResetController {

    private final PasswordResetService resetService;

    public PasswordResetController(PasswordResetService resetService) {
        this.resetService = resetService;
    }

    @GetMapping("/{who:student|recruiter}/forgot-password")
    public String forgotPage(@PathVariable String who, Model model) {
        model.addAttribute("who", who);
        return "auth/forgot-password";
    }

    @PostMapping("/{who:student|recruiter}/forgot-password")
    public String sendCode(@PathVariable String who, @RequestParam String email,
            RedirectAttributes redirectAttributes) {
        resetService.requestCode(type(who), email);
        // The same answer whether or not the account exists. The email is passed as a
        // flash attribute (kept in the session for one request), never in the URL.
        redirectAttributes.addFlashAttribute("email", email.trim());
        redirectAttributes.addFlashAttribute("success",
                "If an account exists for that email, a 6-digit code is on its way. It expires in "
                        + PasswordResetService.CODE_MINUTES + " minutes.");
        return "redirect:/" + who + "/reset-password";
    }

    @GetMapping("/{who:student|recruiter}/reset-password")
    public String resetPage(@PathVariable String who, Model model) {
        model.addAttribute("who", who);
        return "auth/reset-password";
    }

    @PostMapping("/{who:student|recruiter}/reset-password")
    public String reset(@PathVariable String who,
            @RequestParam String email,
            @RequestParam String code,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            Model model,
            RedirectAttributes redirectAttributes) {
        String result = resetService.resetPassword(type(who), email, code, password, confirmPassword);
        if (result.equals("success")) {
            redirectAttributes.addFlashAttribute("success", "Your password has been changed. Please log in.");
            return "redirect:/" + who + "/login";
        }
        model.addAttribute("who", who);
        model.addAttribute("email", email);
        model.addAttribute("error", result);
        return "auth/reset-password";
    }

    private static AccountType type(String who) {
        return who.equals("recruiter") ? AccountType.RECRUITER : AccountType.STUDENT;
    }
}
