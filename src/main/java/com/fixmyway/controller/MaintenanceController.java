package com.fixmyway.controller;

import com.fixmyway.dto.request.MaintenanceRequest;
import com.fixmyway.dto.response.ApiResponse;
import com.fixmyway.dto.response.MaintenanceResponse;
import com.fixmyway.service.MaintenanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Maintenance", description = "Worker road repair operations, start/complete workflow execution, and maintenance audit logs. Requires WORKER or ADMIN role.")
@RestController
@RequestMapping("/api/maintenance")
@RequiredArgsConstructor
@Validated
@SecurityRequirement(name = "bearerAuth")
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    @Operation(
            summary = "Start maintenance repair",
            description = "Initiates road repair on an assigned complaint. Transitions complaint status from ASSIGNED/VERIFIED to IN_PROGRESS and creates an audit record. Requires WORKER or ADMIN role."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Maintenance repair started successfully",
                    content = @Content(schema = @Schema(implementation = MaintenanceResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid request or worker ID is not a registered WORKER"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not the assigned worker or admin"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict: Repair already in progress or maintenance record already exists")
    })
    @PostMapping
    public ResponseEntity<ApiResponse<MaintenanceResponse>> start(@Valid @RequestBody MaintenanceRequest req) {
        MaintenanceResponse response = maintenanceService.start(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Maintenance repair started successfully"));
    }

    @Operation(
            summary = "Complete maintenance repair",
            description = "Marks an active road repair as completed with optional notes. Transitions complaint status from IN_PROGRESS to RESOLVED. Requires WORKER (assigned) or ADMIN role."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Maintenance repair completed successfully",
                    content = @Content(schema = @Schema(implementation = MaintenanceResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not the assigned worker or admin"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Maintenance record not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict: Repair already completed or complaint not in progress")
    })
    @PutMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<MaintenanceResponse>> complete(
            @Parameter(description = "Maintenance record ID", required = true, example = "1")
            @PathVariable @Positive(message = "ID must be positive") Long id,
            @Parameter(description = "Optional completion notes describing repair work done")
            @RequestParam(required = false) @Size(max = 1000, message = "Notes cannot exceed 1000 characters") String notes) {
        MaintenanceResponse response = maintenanceService.complete(id, notes);
        return ResponseEntity.ok(ApiResponse.success(response, "Maintenance repair completed successfully"));
    }

    @Operation(
            summary = "List all maintenance records",
            description = "Retrieves all maintenance repair records across all complaints. Requires WORKER or ADMIN role."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Maintenance records retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller does not have WORKER or ADMIN role")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<List<MaintenanceResponse>>> getAll() {
        List<MaintenanceResponse> responses = maintenanceService.getAll();
        return ResponseEntity.ok(ApiResponse.success(responses, "Maintenance records retrieved successfully"));
    }

    @Operation(
            summary = "Get maintenance record by ID",
            description = "Retrieves maintenance audit record details by record ID. Requires WORKER or ADMIN role."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Maintenance record retrieved successfully",
                    content = @Content(schema = @Schema(implementation = MaintenanceResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller does not have WORKER or ADMIN role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Maintenance record not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MaintenanceResponse>> getById(
            @Parameter(description = "Maintenance record ID", required = true, example = "1")
            @PathVariable @Positive(message = "ID must be positive") Long id) {
        MaintenanceResponse response = maintenanceService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Maintenance record retrieved successfully"));
    }

    @Operation(
            summary = "Get maintenance record by complaint ID",
            description = "Retrieves the active or completed maintenance audit record for a specific complaint ID. Requires WORKER or ADMIN role."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Maintenance record for complaint retrieved successfully",
                    content = @Content(schema = @Schema(implementation = MaintenanceResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller does not have WORKER or ADMIN role"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No maintenance record found for complaint")
    })
    @GetMapping("/complaint/{complaintId}")
    public ResponseEntity<ApiResponse<MaintenanceResponse>> getByComplaint(
            @Parameter(description = "Complaint ID", required = true, example = "10")
            @PathVariable @Positive(message = "Complaint ID must be positive") Long complaintId) {
        MaintenanceResponse response = maintenanceService.getByComplaint(complaintId);
        return ResponseEntity.ok(ApiResponse.success(response, "Maintenance record for complaint retrieved successfully"));
    }

    @Operation(
            summary = "Get maintenance history for worker",
            description = "Retrieves maintenance records assigned to a specific worker. Restricted to the worker themselves (self-access) or an ADMIN."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Worker maintenance records retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller cannot view another worker's maintenance records")
    })
    @GetMapping("/worker/{workerId}")
    public ResponseEntity<ApiResponse<List<MaintenanceResponse>>> getByWorker(
            @Parameter(description = "Worker user ID", required = true, example = "5")
            @PathVariable @Positive(message = "Worker ID must be positive") Long workerId) {
        List<MaintenanceResponse> responses = maintenanceService.getByWorker(workerId);
        return ResponseEntity.ok(ApiResponse.success(responses, "Worker maintenance records retrieved successfully"));
    }
}

