package com.fixmyway.mapper;

import com.fixmyway.dto.request.LocationRequest;
import com.fixmyway.dto.response.LocationResponse;
import com.fixmyway.entity.Location;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class LocationMapper {

    public Location toEntity(LocationRequest request) {
        if (request == null) return null;
        Location location = new Location();
        location.setLatitude(request.getLatitude());
        location.setLongitude(request.getLongitude());
        location.setAddress(request.getAddress());
        location.setCity(request.getCity());
        location.setArea(request.getArea());
        return location;
    }

    public LocationResponse toResponse(Location location) {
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

    public List<LocationResponse> toResponseList(List<Location> locations) {
        if (locations == null) return Collections.emptyList();
        return locations.stream()
                .map(this::toResponse)
                .toList();
    }
}
