package com.fixmyway.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "Payload to initiate maintenance road repair")
@Data
public class MaintenanceRequest {

    @Schema(description = "ID of the assigned complaint to begin repair on", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Complaint id is required")
    @Positive(message = "Complaint id must be positive")
    private Long complaintId;

    @Schema(description = "ID of the assigned worker performing the repair", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Worker id is required")
    @Positive(message = "Worker id must be positive")
    private Long workerId;

    @Schema(description = "Initial repair or operational notes", example = "Crew arrived on site with asphalt roller and warning signage", maxLength = 1000)
    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    private String notes;
}

