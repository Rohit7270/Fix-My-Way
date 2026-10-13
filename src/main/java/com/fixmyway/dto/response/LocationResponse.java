package com.fixmyway.dto.response;

import com.fixmyway.entity.Location;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Municipal location response details")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LocationResponse {

    @Schema(description = "Location ID", example = "10")
    private Long id;

    @Schema(description = "Latitude coordinate", example = "47.6062")
    private Double latitude;

    @Schema(description = "Longitude coordinate", example = "-122.3321")
    private Double longitude;

    @Schema(description = "Physical street address", example = "100 4th Ave")
    private String address;

    @Schema(description = "City name", example = "Seattle")
    private String city;

    @Schema(description = "Municipal zone or neighborhood area", example = "Downtown")
    private String area;

    public static LocationResponse fromEntity(Location location) {
        if (location == null) return null;
        return LocationResponse.builder()
                .id(location.getId())
                .latitude(location.getLatitude())
                .longitude(location.getLongitude())
                .address(location.getAddress())
                .city(location.getCity())
                .area(location.getArea())
                .build();
    }
}
