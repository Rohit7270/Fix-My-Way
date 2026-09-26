package com.fixmyway.dto.response;

import com.fixmyway.entity.MaintenanceRecord;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaintenanceResponse {

    private Long id;
    private Long complaintId;
    private UserResponse worker;
    private String notes;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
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
