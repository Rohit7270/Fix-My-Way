package com.fixmyway.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComplaintRequest {

    @NotNull(message = "Reporter ID is required")
    @Positive(message = "Reporter ID must be positive")
    private Long reporterId;

    @NotNull(message = "Location ID is required")
    @Positive(message = "Location ID must be positive")
    private Long locationId;

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;

    @Size(max = 500, message = "Image URL cannot exceed 500 characters")
    private String imageUrl;

    @Size(max = 20, message = "Severity cannot exceed 20 characters")
    private String severity; // LOW, MEDIUM, HIGH
}
