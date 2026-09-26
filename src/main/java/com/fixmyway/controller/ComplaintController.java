package com.fixmyway.controller;

import com.fixmyway.dto.request.AssignWorkerRequest;
import com.fixmyway.dto.request.ComplaintRequest;
import com.fixmyway.dto.request.StatusUpdateRequest;
import com.fixmyway.dto.response.ApiResponse;
import com.fixmyway.dto.response.ComplaintResponse;
import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import com.fixmyway.service.ComplaintService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
@Validated
public class ComplaintController {

    private final ComplaintService complaintService;

    /**
     * Registers a new road maintenance complaint via structured JSON.
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<ComplaintResponse>> register(
            @Valid @RequestBody ComplaintRequest request) {
        Complaint complaint = complaintService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(ComplaintResponse.fromEntity(complaint), "Complaint registered successfully"));
    }

    /**
     * Registers a new complaint with an optional image file upload.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ComplaintResponse>> registerWithImage(
            @RequestParam @Positive(message = "reporterId must be a positive number") Long reporterId,
            @RequestParam @Positive(message = "locationId must be a positive number") Long locationId,
            @RequestParam(required = false) @Size(max = 1000, message = "Description cannot exceed 1000 characters") String description,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) MultipartFile image) {
        Complaint complaint = complaintService.registerWithFile(reporterId, locationId, description, severity, image);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(ComplaintResponse.fromEntity(complaint), "Complaint registered successfully with image"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ComplaintResponse>>> getAll(
            @RequestParam(required = false) ComplaintStatus status) {
        List<Complaint> complaints = (status != null)
                ? complaintService.getByStatus(status)
                : complaintService.getAll();
        List<ComplaintResponse> responses = complaints.stream()
                .map(ComplaintResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(responses, "Complaints retrieved successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ComplaintResponse>> getById(
            @PathVariable @Positive(message = "Complaint ID must be positive") Long id) {
        Complaint complaint = complaintService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(ComplaintResponse.fromEntity(complaint), "Complaint retrieved successfully"));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<ComplaintResponse>>> getByUser(
            @PathVariable @Positive(message = "User ID must be positive") Long userId) {
        List<ComplaintResponse> responses = complaintService.getByUser(userId).stream()
                .map(ComplaintResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(responses, "User complaints retrieved successfully"));
    }

    @GetMapping("/location/{locationId}")
    public ResponseEntity<ApiResponse<List<ComplaintResponse>>> getByLocation(
            @PathVariable @Positive(message = "Location ID must be positive") Long locationId) {
        List<ComplaintResponse> responses = complaintService.getByLocation(locationId).stream()
                .map(ComplaintResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(responses, "Location complaints retrieved successfully"));
    }

    @GetMapping("/worker/{workerId}")
    public ResponseEntity<ApiResponse<List<ComplaintResponse>>> getByWorker(
            @PathVariable @Positive(message = "Worker ID must be positive") Long workerId) {
        List<ComplaintResponse> responses = complaintService.getByWorker(workerId).stream()
                .map(ComplaintResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(responses, "Worker complaints retrieved successfully"));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ComplaintResponse>> updateStatus(
            @PathVariable @Positive(message = "Complaint ID must be positive") Long id,
            @Valid @RequestBody StatusUpdateRequest req) {
        Complaint updated = complaintService.updateStatus(id, req.getStatus());
        return ResponseEntity.ok(ApiResponse.success(ComplaintResponse.fromEntity(updated), "Complaint status updated to " + req.getStatus()));
    }

    @PutMapping("/{id}/assign")
    public ResponseEntity<ApiResponse<ComplaintResponse>> assignWorker(
            @PathVariable @Positive(message = "Complaint ID must be positive") Long id,
            @Valid @RequestBody AssignWorkerRequest req) {
        Complaint updated = complaintService.assignWorker(id, req.getWorkerId());
        return ResponseEntity.ok(ApiResponse.success(ComplaintResponse.fromEntity(updated), "Complaint assigned to worker successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable @Positive(message = "Complaint ID must be positive") Long id) {
        complaintService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Complaint deleted successfully"));
    }
}
