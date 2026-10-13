package com.fixmyway.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "Payload for creating a geographic location zone")
@Data
public class LocationRequest {

    @Schema(description = "Latitude coordinate (-90.0 to 90.0)", example = "47.6062", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Latitude is required")
    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    private Double latitude;

    @Schema(description = "Longitude coordinate (-180.0 to 180.0)", example = "-122.3321", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Longitude is required")
    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    private Double longitude;

    @Schema(description = "Street address or landmark", example = "100 4th Ave", maxLength = 255)
    @Size(max = 255, message = "Address cannot exceed 255 characters")
    private String address;

    @Schema(description = "City name", example = "Seattle", maxLength = 100)
    @Size(max = 100, message = "City cannot exceed 100 characters")
    private String city;

    @Schema(description = "Neighborhood or zone area", example = "Downtown", maxLength = 100)
    @Size(max = 100, message = "Area cannot exceed 100 characters")
    private String area;
}

