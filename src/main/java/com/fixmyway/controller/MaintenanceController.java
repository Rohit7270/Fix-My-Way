package com.fixmyway.controller;

import com.fixmyway.dto.request.MaintenanceRequest;
import com.fixmyway.dto.response.ApiResponse;
import com.fixmyway.dto.response.MaintenanceResponse;
import com.fixmyway.entity.MaintenanceRecord;
import com.fixmyway.service.MaintenanceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/maintenance")
@RequiredArgsConstructor
@Validated
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    @PostMapping
    public ResponseEntity<ApiResponse<MaintenanceResponse>> start(@Valid @RequestBody MaintenanceRequest req) {
        MaintenanceRecord record = maintenanceService.start(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(MaintenanceResponse.fromEntity(record), "Maintenance repair started successfully"));
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<MaintenanceResponse>> complete(
            @PathVariable @Positive(message = "ID must be positive") Long id,
            @RequestParam(required = false) @Size(max = 1000, message = "Notes cannot exceed 1000 characters") String notes) {
        MaintenanceRecord record = maintenanceService.complete(id, notes);
        return ResponseEntity.ok(ApiResponse.success(MaintenanceResponse.fromEntity(record), "Maintenance repair completed successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<MaintenanceResponse>>> getAll() {
        List<MaintenanceRecord> records = maintenanceService.getAll();
        List<MaintenanceResponse> responses = records.stream().map(MaintenanceResponse::fromEntity).toList();
        return ResponseEntity.ok(ApiResponse.success(responses, "Maintenance records retrieved successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MaintenanceResponse>> getById(
            @PathVariable @Positive(message = "ID must be positive") Long id) {
        MaintenanceRecord record = maintenanceService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(MaintenanceResponse.fromEntity(record), "Maintenance record retrieved successfully"));
    }

    @GetMapping("/complaint/{complaintId}")
    public ResponseEntity<ApiResponse<MaintenanceResponse>> getByComplaint(
            @PathVariable @Positive(message = "Complaint ID must be positive") Long complaintId) {
        MaintenanceRecord record = maintenanceService.getByComplaint(complaintId);
        return ResponseEntity.ok(ApiResponse.success(MaintenanceResponse.fromEntity(record), "Maintenance record for complaint retrieved successfully"));
    }

    @GetMapping("/worker/{workerId}")
    public ResponseEntity<ApiResponse<List<MaintenanceResponse>>> getByWorker(
            @PathVariable @Positive(message = "Worker ID must be positive") Long workerId) {
        List<MaintenanceRecord> records = maintenanceService.getByWorker(workerId);
        List<MaintenanceResponse> responses = records.stream().map(MaintenanceResponse::fromEntity).toList();
        return ResponseEntity.ok(ApiResponse.success(responses, "Worker maintenance records retrieved successfully"));
    }
}
