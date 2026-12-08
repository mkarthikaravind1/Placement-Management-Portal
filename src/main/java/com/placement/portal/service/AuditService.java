package com.placement.portal.service;

import com.placement.portal.entity.AuditLog;
import com.placement.portal.repository.AuditLogRepository;
import com.placement.portal.security.PortalUser;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.Locale;

// The audit trail. record(...) takes the signed-in user from Spring Security, so callers
// only say what happened. A failure to write the log never breaks the action itself.
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    public void record(String action, String details) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof PortalUser user) {
            recordAs(user.getRole().name(), user.getEmail(), action, details);
        } else {
            recordAs("ANONYMOUS", null, action, details);
        }
    }

    public void recordAs(String role, String email, String action, String details) {
        try {
            String text = details == null ? null : details.length() > 1000 ? details.substring(0, 1000) : details;
            repository.save(new AuditLog(role, email, action, text, clientIp()));
        } catch (RuntimeException e) {
            log.warn("Could not write audit entry {} {}", action, details, e);
        }
    }

    public Page<AuditLog> search(String role, String action, String q, int page, int size) {
        String like = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        return repository.search(blankToNull(role), blankToNull(action), like, PageRequest.of(Math.max(page, 0), size));
    }

    public List<String> actions() {
        return repository.findActions();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static String clientIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            return request.getRemoteAddr();
        }
        return null;
    }
}
