package com.fixmyway.dto.response;

import com.fixmyway.entity.MaintenanceRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Schema(description = "Maintenance repair audit record response")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaintenanceResponse {

    @Schema(description = "Maintenance record ID", example = "5")
    private Long id;

    @Schema(description = "Complaint ID being repaired", example = "10")
    private Long complaintId;

    @Schema(description = "Field worker executing the repair")
    private UserResponse worker;

    @Schema(description = "Repair completion notes", example = "Pothole filled with cold-mix asphalt and compacted")
    private String notes;

    @Schema(description = "Repair start timestamp", example = "2026-10-12T11:00:00")
    private LocalDateTime startedAt;

    @Schema(description = "Repair completion timestamp", example = "2026-10-12T13:30:00")
    private LocalDateTime completedAt;

    @Schema(description = "Maintenance workflow status: STARTED or COMPLETED", example = "COMPLETED")
    private String status;

    public static MaintenanceResponse fromEntity(MaintenanceRecord record) {
        if (record == null) return null;
        return MaintenanceResponse.builder()
                .id(record.getId())
                .complaintId(record.getComplaint() != null ? record.getComplaint().getId() : null)
                .worker(record.getWorker() != null ? UserResponse.fromEntity(record.getWorker()) : null)
                .notes(record.getNotes())
                .startedAt(record.getStartedAt())
                .completedAt(record.getCompletedAt())
                .status(record.getStatus())
                .build();
    }
}
