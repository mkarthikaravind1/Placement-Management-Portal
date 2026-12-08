package com.placement.portal.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.net.URI;
import java.time.format.DateTimeParseException;

// Turns bad input (a missing field, "abc" in a number field, an invalid date,
// a database constraint) into a friendly error message on the previous page,
// instead of the Whitelabel 400/500 error page.
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public String handleMissingParam(MissingServletRequestParameterException e,
            HttpServletRequest request) {
        return redirectBack(request, "Please fill in the " + e.getParameterName() + " field");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleTypeMismatch(MethodArgumentTypeMismatchException e,
            HttpServletRequest request) {
        return redirectBack(request, "Invalid value for " + e.getName());
    }

    @ExceptionHandler({ DateTimeParseException.class, IllegalArgumentException.class })
    public String handleBadValue(RuntimeException e, HttpServletRequest request) {
        return redirectBack(request, "Invalid input. Please check the values and try again.");
    }

    // A file bigger than spring.servlet.multipart.max-file-size
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleTooLarge(MaxUploadSizeExceededException e, HttpServletRequest request) {
        return redirectBack(request, "The file is too large. Resumes must be 2 MB or smaller");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String handleDataIntegrity(DataIntegrityViolationException e,
            HttpServletRequest request) {
        log.warn("Database constraint violated on {}", request.getRequestURI(), e);
        return redirectBack(request,
                "This action conflicts with existing data (duplicate or linked records).");
    }

    // Redirects to the page the user came from, with the message as a flash "error".
    private String redirectBack(HttpServletRequest request, String message) {
        RequestContextUtils.getOutputFlashMap(request).put("error", message);
        return "redirect:" + previousPath(request);
    }

    // Only the path of the Referer is used (never its host), so this can
    // never redirect the user to another website.
    private String previousPath(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null) {
            try {
                String path = URI.create(referer).getPath();
                if (path != null && path.startsWith("/") && !path.startsWith("//")) {
                    return path;
                }
            } catch (IllegalArgumentException ignored) {
                // malformed Referer - fall through to the default below
            }
        }
        return request.getRequestURI().startsWith("/admin") ? "/admin/dashboard" : "/";
    }
}
