package com.fixmyway.dto.response;

import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Road maintenance complaint response model")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComplaintResponse {

    @Schema(description = "Complaint unique identifier", example = "10")
    private Long id;

    @Schema(description = "Detailed road hazard or damage description", example = "Deep pothole causing vehicular damage near intersection")
    private String description;

    @Schema(description = "Relative URL to uploaded road damage photo", example = "/api/complaints/images/a1b2c3d4.jpg")
    private String imageUrl;

    @Schema(description = "Current complaint workflow status", example = "PENDING")
    private ComplaintStatus status;

    @Schema(description = "Hazard severity level (LOW, MEDIUM, HIGH)", example = "HIGH")
    private String severity;

    @Schema(description = "Reporting citizen details (sanitized to summary for public views; full details for self/admin views)")
    private UserSummaryResponse reportedBy;

    @Schema(description = "Geographic location of the road complaint")
    private LocationResponse location;

    @Schema(description = "Assigned field maintenance worker (sanitized to summary for citizen/public views; full details for worker/admin views)")
    private UserSummaryResponse assignedWorker;

    @Schema(description = "Complaint submission timestamp", example = "2026-10-12T10:15:30")
    private LocalDateTime createdAt;

    @Schema(description = "Last status transition or update timestamp", example = "2026-10-12T11:45:00")
    private LocalDateTime updatedAt;

    public static ComplaintResponse fromEntity(Complaint complaint) {
        if (complaint == null) return null;
        return ComplaintResponse.builder()
                .id(complaint.getId())
                .description(complaint.getDescription())
                .imageUrl(complaint.getImageUrl())
                .status(complaint.getStatus())
                .severity(complaint.getSeverity())
                .reportedBy(complaint.getReportedBy() != null ? UserSummaryResponse.fromEntity(complaint.getReportedBy()) : null)
                .location(complaint.getLocation() != null ? LocationResponse.fromEntity(complaint.getLocation()) : null)
                .assignedWorker(complaint.getAssignedWorker() != null ? UserSummaryResponse.fromEntity(complaint.getAssignedWorker()) : null)
                .createdAt(complaint.getCreatedAt())
                .updatedAt(complaint.getUpdatedAt())
                .build();
    }
}
