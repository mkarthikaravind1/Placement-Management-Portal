package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Departments;
import com.placement.portal.security.PortalUser;
import com.placement.portal.service.BellService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

// Values every page can use, e.g. the department dropdowns and the pipeline stages.
@ControllerAdvice
public class GlobalModelAttributes {

    private final BellService bellService;

    public GlobalModelAttributes(BellService bellService) {
        this.bellService = bellService;
    }

    // The navbar bell for whoever is signed in to this area (null on public pages)
    @ModelAttribute("bell")
    public BellService.Bell bell(@AuthenticationPrincipal PortalUser user, HttpServletRequest request) {
        if (user == null || "XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return null;
        }
        return bellService.bellFor(user);
    }

    @ModelAttribute("departments")
    public List<String> departments() {
        return Departments.ALL;
    }

    // Forward stages shown in the progress bar (Applied .. Selected)
    @ModelAttribute("pipelineStages")
    public List<Application.Status> pipelineStages() {
        return Application.Status.pipeline().stream().filter(s -> s.getStep() > 0).toList();
    }

    @ModelAttribute("totalSteps")
    public int totalSteps() {
        return Application.Status.totalSteps();
    }
}
