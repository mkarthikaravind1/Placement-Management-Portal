package com.placement.portal.controller;

import com.placement.portal.security.PortalUser;
import com.placement.portal.service.BellService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.net.URI;

// Clicking a notification, and "mark all as read". The URL area (/student, /admin, /recruiter)
// is protected by that area's login, and a notification only opens for its own recipient.
@Controller
public class BellController {

    private final BellService bellService;

    public BellController(BellService bellService) {
        this.bellService = bellService;
    }

    @GetMapping("/{area:student|admin|recruiter}/notifications/{id}")
    public String open(@PathVariable String area, @PathVariable Long id, @AuthenticationPrincipal PortalUser user) {
        String link = bellService.open(id, user).orElse(null);
        return "redirect:" + (isInternal(link, area) ? link : "/" + area + "/dashboard");
    }

    @PostMapping("/{area:student|admin|recruiter}/notifications/read-all")
    public String readAll(@PathVariable String area, @AuthenticationPrincipal PortalUser user,
            HttpServletRequest request) {
        bellService.markAllRead(user);
        String back = refererPath(request);
        return "redirect:" + (isInternal(back, area) ? back : "/" + area + "/dashboard");
    }

    // Only ever redirect to a page in the same area of this site
    private static boolean isInternal(String path, String area) {
        return path != null && path.startsWith("/" + area + "/") && !path.startsWith("//") && !path.contains("\\");
    }

    private static String refererPath(HttpServletRequest request) {
        try {
            String referer = request.getHeader("Referer");
            return referer == null ? null : URI.create(referer).getPath();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
