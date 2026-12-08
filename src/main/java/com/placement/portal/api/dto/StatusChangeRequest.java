package com.placement.portal.api.dto;

import com.placement.portal.entity.Application;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Body of PATCH .../applications/{id}/status
public record StatusChangeRequest(
        @NotNull @Schema(description = "The stage to move the application to", example = "SHORTLISTED")
        Application.Status status,
        @Size(max = 500) @Schema(description = "Optional note, shown to the student", example = "Cleared the coding test")
        String note) {
}
