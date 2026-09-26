package com.fixmyway.dto.response;

import com.fixmyway.entity.Location;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LocationResponse {

    private Long id;
    private Double latitude;
    private Double longitude;
    private String address;
    private String city;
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
