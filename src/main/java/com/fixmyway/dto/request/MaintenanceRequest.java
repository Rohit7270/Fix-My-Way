package com.fixmyway.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MaintenanceRequest {

    @NotNull(message = "Complaint id is required")
    @Positive(message = "Complaint id must be positive")
    private Long complaintId;

    @NotNull(message = "Worker id is required")
    @Positive(message = "Worker id must be positive")
    private Long workerId;

    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    private String notes;
}

