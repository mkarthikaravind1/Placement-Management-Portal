package com.placement.portal.controller;

import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import java.util.stream.Collectors;

// Turns validation errors into one readable message for the flash/error alert.
final class ValidationMessages {

    private ValidationMessages() {
    }

    static String join(BindingResult result) {
        return result.getFieldErrors().stream()
                .map(ValidationMessages::message)
                .distinct()
                .collect(Collectors.joining(". "));
    }

    private static String message(FieldError error) {
        // A type-conversion failure (e.g. "abc" typed into a number or date field)
        // has a technical default message, so replace it with a friendly one.
        if (error.isBindingFailure()) {
            return "Invalid value for " + error.getField();
        }
        return error.getDefaultMessage();
    }
}
