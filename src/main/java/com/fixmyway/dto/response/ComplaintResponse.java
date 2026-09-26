package com.fixmyway.dto.response;

import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComplaintResponse {

    private Long id;
    private String description;
    private String imageUrl;
    private ComplaintStatus status;
    private String severity;
    private UserResponse reportedBy;
    private LocationResponse location;
    private UserResponse assignedWorker;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ComplaintResponse fromEntity(Complaint complaint) {
        if (complaint == null) return null;
        return ComplaintResponse.builder()
                .id(complaint.getId())
                .description(complaint.getDescription())
                .imageUrl(complaint.getImageUrl())
                .status(complaint.getStatus())
                .severity(complaint.getSeverity())
                .reportedBy(complaint.getReportedBy() != null ? UserResponse.fromEntity(complaint.getReportedBy()) : null)
                .location(complaint.getLocation() != null ? LocationResponse.fromEntity(complaint.getLocation()) : null)
                .assignedWorker(complaint.getAssignedWorker() != null ? UserResponse.fromEntity(complaint.getAssignedWorker()) : null)
                .createdAt(complaint.getCreatedAt())
                .updatedAt(complaint.getUpdatedAt())
                .build();
    }
}
