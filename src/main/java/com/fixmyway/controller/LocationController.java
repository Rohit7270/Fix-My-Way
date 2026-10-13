package com.fixmyway.controller;

import com.fixmyway.dto.request.LocationRequest;
import com.fixmyway.dto.response.ApiResponse;
import com.fixmyway.dto.response.LocationResponse;
import com.fixmyway.service.LocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Locations", description = "Municipal geographic location and coordinate management endpoints")
@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
@Validated
public class LocationController {

    private final LocationService locationService;

    @Operation(
            summary = "Create location",
            description = "Creates a new municipal geographic location zone with coordinates (latitude, longitude), address, city, and area. Requires authentication.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Location created successfully",
                    content = @Content(schema = @Schema(implementation = LocationResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed for request parameters"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthenticated")
    })
    @PostMapping
    public ResponseEntity<ApiResponse<LocationResponse>> create(@Valid @RequestBody LocationRequest req) {
        LocationResponse response = locationService.create(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Location created successfully"));
    }

    @Operation(
            summary = "List locations",
            description = "Public endpoint to retrieve all registered locations or filter locations by city name."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Locations retrieved successfully")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<List<LocationResponse>>> getAll(
            @Parameter(description = "Filter locations by city name (e.g. Seattle, Springfield)")
            @RequestParam(required = false) String city) {
        List<LocationResponse> responses = (city != null) ? locationService.getByCity(city) : locationService.getAll();
        return ResponseEntity.ok(ApiResponse.success(responses, "Locations retrieved successfully"));
    }

    @Operation(
            summary = "Get location by ID",
            description = "Public endpoint to retrieve geographic location coordinates and address details by ID."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Location retrieved successfully",
                    content = @Content(schema = @Schema(implementation = LocationResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Location not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<LocationResponse>> getById(
            @Parameter(description = "Unique ID of the location", required = true, example = "1")
            @PathVariable @Positive(message = "ID must be positive") Long id) {
        LocationResponse response = locationService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Location retrieved successfully"));
    }
}

