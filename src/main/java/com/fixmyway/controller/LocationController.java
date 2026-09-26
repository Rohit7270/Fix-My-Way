package com.fixmyway.controller;

import com.fixmyway.dto.request.LocationRequest;
import com.fixmyway.dto.response.ApiResponse;
import com.fixmyway.dto.response.LocationResponse;
import com.fixmyway.entity.Location;
import com.fixmyway.service.LocationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
@Validated
public class LocationController {

    private final LocationService locationService;

    @PostMapping
    public ResponseEntity<ApiResponse<LocationResponse>> create(@Valid @RequestBody LocationRequest req) {
        Location created = locationService.create(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(LocationResponse.fromEntity(created), "Location created successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<LocationResponse>>> getAll(@RequestParam(required = false) String city) {
        List<Location> locations = (city != null) ? locationService.getByCity(city) : locationService.getAll();
        List<LocationResponse> responses = locations.stream().map(LocationResponse::fromEntity).toList();
        return ResponseEntity.ok(ApiResponse.success(responses, "Locations retrieved successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<LocationResponse>> getById(
            @PathVariable @Positive(message = "ID must be positive") Long id) {
        Location location = locationService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(LocationResponse.fromEntity(location), "Location retrieved successfully"));
    }
}
