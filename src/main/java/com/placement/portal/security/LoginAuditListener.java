package com.placement.portal.security;

import com.placement.portal.service.AuditService;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

// Writes every sign-in (and every failed attempt) to the audit log
@Component
public class LoginAuditListener {

    private final AuditService auditService;

    public LoginAuditListener(AuditService auditService) {
        this.auditService = auditService;
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        if (event.getAuthentication().getPrincipal() instanceof PortalUser user) {
            auditService.recordAs(user.getRole().name(), user.getEmail(), "LOGIN", "Signed in");
        }
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        String email = String.valueOf(event.getAuthentication().getPrincipal());
        auditService.recordAs(areaOfRequest(), email.length() > 200 ? email.substring(0, 200) : email,
                "LOGIN_FAILED", event.getException().getClass().getSimpleName().replace("Exception", ""));
    }

    // /admin/login or /api/admin/** -> ADMIN, /recruiter/login or /api/recruiter/** -> RECRUITER,
    // otherwise STUDENT
    private static String areaOfRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            String uri = attrs.getRequest().getRequestURI();
            if (uri.startsWith("/api/")) {
                uri = uri.substring(4);
            }
            if (uri.startsWith("/admin")) {
                return "ADMIN";
            }
            if (uri.startsWith("/recruiter")) {
                return "RECRUITER";
            }
        }
        return "STUDENT";
    }
}
