package com.placement.portal.controller;

import com.placement.portal.entity.Application;
import com.placement.portal.entity.Departments;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

// Values every page can use, e.g. the department dropdowns and the pipeline stages.
@ControllerAdvice
public class GlobalModelAttributes {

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
