package com.fixmyway.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Structured JSON payload for registering a road maintenance complaint")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComplaintRequest {

    @Schema(description = "Optional citizen reporter ID (defaults to authenticated citizen; only admins may file on behalf of others)", example = "1")
    @Positive(message = "Reporter ID must be positive")
    private Long reporterId;

    @Schema(description = "Location ID where hazard exists", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Location ID is required")
    @Positive(message = "Location ID must be positive")
    private Long locationId;

    @Schema(description = "Road damage description", example = "Deep pothole on the right lane near traffic light", maxLength = 1000)
    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;

    @Schema(description = "Optional external or pre-uploaded image URL", example = "/api/complaints/images/hazard1.jpg", maxLength = 500)
    @Size(max = 500, message = "Image URL cannot exceed 500 characters")
    private String imageUrl;

    @Schema(description = "Severity level of hazard: LOW, MEDIUM, or HIGH (default: MEDIUM)", example = "HIGH", allowableValues = {"LOW", "MEDIUM", "HIGH"})
    @Size(max = 20, message = "Severity cannot exceed 20 characters")
    private String severity; // LOW, MEDIUM, HIGH
}
