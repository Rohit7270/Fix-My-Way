package com.fixmyway.controller;

import com.fixmyway.dto.request.AssignWorkerRequest;
import com.fixmyway.dto.request.ComplaintRequest;
import com.fixmyway.dto.request.StatusUpdateRequest;
import com.fixmyway.dto.response.ApiResponse;
import com.fixmyway.dto.response.ComplaintResponse;
import com.fixmyway.dto.response.PagedResponse;
import com.fixmyway.entity.ComplaintStatus;
import com.fixmyway.exception.ResourceNotFoundException;
import com.fixmyway.service.ComplaintService;
import com.fixmyway.util.PaginationUtils;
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
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.Path;

@Tag(name = "Complaints", description = "Road maintenance complaint registration, searching, pagination, filtering, worker assignment, and status lifecycle")
@RestController
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
@Validated
public class ComplaintController {

    private final ComplaintService complaintService;

    @Operation(
            summary = "Register complaint (JSON)",
            description = "Registers a new road maintenance complaint via structured JSON. Requires authentication. Citizen reporter ID defaults to the authenticated user unless caller is ADMIN.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Complaint registered successfully",
                    content = @Content(schema = @Schema(implementation = ComplaintResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed for request parameters"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthenticated: Authentication required to file complaints"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Citizens cannot file complaints on behalf of other users")
    })
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<ComplaintResponse>> register(
            @Valid @RequestBody ComplaintRequest request) {
        ComplaintResponse response = complaintService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Complaint registered successfully"));
    }

    @Operation(
            summary = "Register complaint with image upload (Multipart)",
            description = "Registers a new road maintenance complaint with an optional image file upload (JPEG, PNG, WebP up to 10MB). Validates image magic bytes. Requires authentication.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Complaint registered successfully with image",
                    content = @Content(schema = @Schema(implementation = ComplaintResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid file type, corrupted image, or validation error"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthenticated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "413", description = "Payload Too Large: File exceeds 10MB limit")
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ComplaintResponse>> registerWithImage(
            @Parameter(description = "Optional reporter ID (defaults to authenticated citizen; only admins can specify other users)")
            @RequestParam(required = false) @Positive(message = "reporterId must be a positive number") Long reporterId,
            @Parameter(description = "Location ID where road hazard is observed", required = true, example = "1")
            @RequestParam @Positive(message = "locationId must be a positive number") Long locationId,
            @Parameter(description = "Complaint description (up to 1000 characters)")
            @RequestParam(required = false) @Size(max = 1000, message = "Description cannot exceed 1000 characters") String description,
            @Parameter(description = "Complaint severity level: LOW, MEDIUM, or HIGH")
            @RequestParam(required = false) String severity,
            @Parameter(description = "Optional road hazard image (JPEG, PNG, WebP)")
            @RequestParam(required = false) MultipartFile image) {
        ComplaintResponse response = complaintService.registerWithFile(reporterId, locationId, description, severity, image);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Complaint registered successfully with image"));
    }

    @Operation(
            summary = "Get complaint image",
            description = "Public endpoint to retrieve an uploaded road hazard image file by filename."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Image retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid filename format or path traversal attempt"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Image file not found")
    })
    @GetMapping("/images/{filename:.+}")
    public ResponseEntity<Resource> getImage(
            @Parameter(description = "Filename of the stored image", required = true, example = "abc-123.jpg")
            @PathVariable String filename) {
        Path filePath = complaintService.getImageFilePath(filename);
        MediaType mediaType = complaintService.validateAndGetImageMediaType(filePath);
        try {
            Resource resource = new UrlResource(filePath.toUri());
            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                    .body(resource);
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("Could not read image file: " + filename);
        }
    }

    @Operation(
            summary = "List complaints (Paginated, Filtered, and Sorted)",
            description = "Public endpoint to browse road maintenance complaints with multi-parameter filtering, pagination, and sorting. Supported sort properties: id, createdAt, updatedAt, status, severity. Size limit: 1-100 (default 20). Returns sanitized reporter and worker summaries (id and name only)."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Complaints retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid filter value, unknown sort property, or invalid page/size"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Filtering by worker requires WORKER or ADMIN; filtering by reporter requires self or ADMIN")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<ComplaintResponse>>> getAll(
            @Parameter(description = "Filter by status: PENDING, VERIFIED, ASSIGNED, IN_PROGRESS, RESOLVED, REJECTED")
            @RequestParam(required = false) ComplaintStatus status,
            @Parameter(description = "Filter by severity: LOW, MEDIUM, HIGH")
            @RequestParam(required = false) String severity,
            @Parameter(description = "Filter by location ID")
            @RequestParam(required = false) Long locationId,
            @Parameter(description = "Filter by assigned worker ID (requires WORKER self or ADMIN)")
            @RequestParam(required = false) Long assignedWorkerId,
            @Parameter(description = "Filter by reporter ID (requires CITIZEN self or ADMIN)")
            @RequestParam(required = false) Long reporterId,
            @Parameter(description = "Zero-based page index (default 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (1-100, default 20)")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort parameters (property[,asc|desc]). Default: createdAt,desc. Allowed: id, createdAt, updatedAt, status, severity")
            @RequestParam(defaultValue = "createdAt,desc") String[] sort) {
        Pageable pageable = PaginationUtils.buildPageable(page, size, sort);
        PagedResponse<ComplaintResponse> responses = complaintService.getFiltered(
                status, severity, locationId, assignedWorkerId, reporterId, pageable);
        return ResponseEntity.ok(ApiResponse.success(responses, "Complaints retrieved successfully"));
    }

    @Operation(
            summary = "Get complaint by ID",
            description = "Public endpoint to retrieve road maintenance complaint details by ID. Both reporter and worker profiles are sanitized to user summaries (id and name only)."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Complaint retrieved successfully",
                    content = @Content(schema = @Schema(implementation = ComplaintResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Complaint not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ComplaintResponse>> getById(
            @Parameter(description = "Complaint ID", required = true, example = "1")
            @PathVariable @Positive(message = "Complaint ID must be positive") Long id) {
        ComplaintResponse response = complaintService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Complaint retrieved successfully"));
    }

    @Operation(
            summary = "List complaints by user ID (Self or Admin)",
            description = "Retrieves paginated complaints filed by a specific user. Restricted to the user themselves (self-access) or an ADMIN. Citizen callers see their own personal contact details; worker contact details remain sanitized.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User complaints retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not authorized to view another user's complaints")
    })
    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<PagedResponse<ComplaintResponse>>> getByUser(
            @Parameter(description = "User ID", required = true, example = "1")
            @PathVariable @Positive(message = "User ID must be positive") Long userId,
            @Parameter(description = "Page index (default 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (1-100, default 20)")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort parameters (e.g. createdAt,desc)")
            @RequestParam(defaultValue = "createdAt,desc") String[] sort) {
        Pageable pageable = PaginationUtils.buildPageable(page, size, sort);
        PagedResponse<ComplaintResponse> responses = complaintService.getByUser(userId, pageable);
        return ResponseEntity.ok(ApiResponse.success(responses, "User complaints retrieved successfully"));
    }

    @Operation(
            summary = "List complaints by location ID",
            description = "Public endpoint to retrieve paginated complaints reported at a specific location zone."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Location complaints retrieved successfully")
    })
    @GetMapping("/location/{locationId}")
    public ResponseEntity<ApiResponse<PagedResponse<ComplaintResponse>>> getByLocation(
            @Parameter(description = "Location ID", required = true, example = "1")
            @PathVariable @Positive(message = "Location ID must be positive") Long locationId,
            @Parameter(description = "Page index (default 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (1-100, default 20)")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort parameters (e.g. createdAt,desc)")
            @RequestParam(defaultValue = "createdAt,desc") String[] sort) {
        Pageable pageable = PaginationUtils.buildPageable(page, size, sort);
        PagedResponse<ComplaintResponse> responses = complaintService.getByLocation(locationId, pageable);
        return ResponseEntity.ok(ApiResponse.success(responses, "Location complaints retrieved successfully"));
    }

    @Operation(
            summary = "List complaints assigned to worker (Self or Admin)",
            description = "Retrieves paginated complaints assigned to a specific worker. Restricted to the worker themselves (self-access) or an ADMIN. Worker callers see their own personal contact details; citizen contact details remain sanitized.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Worker complaints retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not authorized to view another worker's complaints")
    })
    @GetMapping("/worker/{workerId}")
    public ResponseEntity<ApiResponse<PagedResponse<ComplaintResponse>>> getByWorker(
            @Parameter(description = "Worker user ID", required = true, example = "2")
            @PathVariable @Positive(message = "Worker ID must be positive") Long workerId,
            @Parameter(description = "Page index (default 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (1-100, default 20)")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort parameters (e.g. createdAt,desc)")
            @RequestParam(defaultValue = "createdAt,desc") String[] sort) {
        Pageable pageable = PaginationUtils.buildPageable(page, size, sort);
        PagedResponse<ComplaintResponse> responses = complaintService.getByWorker(workerId, pageable);
        return ResponseEntity.ok(ApiResponse.success(responses, "Worker complaints retrieved successfully"));
    }

    @Operation(
            summary = "Update complaint status (Admin)",
            description = "Administrative endpoint to update general workflow status (VERIFIED, REJECTED). IN_PROGRESS and RESOLVED transitions must be performed via the maintenance workflow. ASSIGNED must be performed via worker assignment. Requires ADMIN role.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Complaint status updated successfully",
                    content = @Content(schema = @Schema(implementation = ComplaintResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not an ADMIN"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Complaint not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict: Invalid status transition or attempting maintenance transition directly")
    })
    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ComplaintResponse>> updateStatus(
            @Parameter(description = "Complaint ID", required = true, example = "1")
            @PathVariable @Positive(message = "Complaint ID must be positive") Long id,
            @Valid @RequestBody StatusUpdateRequest req) {
        if (req.getStatus() == ComplaintStatus.IN_PROGRESS || req.getStatus() == ComplaintStatus.RESOLVED) {
            throw new IllegalStateException("Cannot transition to " + req.getStatus() + " via general status update; use maintenance workflow");
        }
        if (req.getStatus() == ComplaintStatus.ASSIGNED) {
            throw new IllegalStateException("Use /api/complaints/{id}/assign to assign a worker");
        }
        ComplaintResponse response = complaintService.updateStatus(id, req.getStatus());
        return ResponseEntity.ok(ApiResponse.success(response, "Complaint status updated to " + req.getStatus()));
    }

    @Operation(
            summary = "Assign worker to complaint (Admin)",
            description = "Administrative endpoint to assign a registered worker to a complaint, transitioning status to ASSIGNED. Requires ADMIN role.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Complaint assigned to worker successfully",
                    content = @Content(schema = @Schema(implementation = ComplaintResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "User is not a registered WORKER"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not an ADMIN"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Complaint or worker not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict: Cannot assign terminal complaint or reassign in-progress maintenance")
    })
    @PutMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ComplaintResponse>> assignWorker(
            @Parameter(description = "Complaint ID", required = true, example = "1")
            @PathVariable @Positive(message = "Complaint ID must be positive") Long id,
            @Valid @RequestBody AssignWorkerRequest req) {
        ComplaintResponse response = complaintService.assignWorker(id, req.getWorkerId());
        return ResponseEntity.ok(ApiResponse.success(response, "Complaint assigned to worker successfully"));
    }

    @Operation(
            summary = "Delete complaint",
            description = "Deletes a complaint. Restricted to the citizen reporter when in PENDING status, or an ADMIN.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Complaint deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not authorized to delete another user's complaint"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Complaint not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict: Only complaints in PENDING status can be deleted by reporter")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @Parameter(description = "Complaint ID", required = true, example = "1")
            @PathVariable @Positive(message = "Complaint ID must be positive") Long id) {
        complaintService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Complaint deleted successfully"));
    }
}

