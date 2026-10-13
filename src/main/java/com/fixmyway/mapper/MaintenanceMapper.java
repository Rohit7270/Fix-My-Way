package com.fixmyway.mapper;

import com.fixmyway.dto.request.MaintenanceRequest;
import com.fixmyway.dto.response.MaintenanceResponse;
import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.MaintenanceRecord;
import com.fixmyway.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
public class MaintenanceMapper {

    private final UserMapper userMapper;

    public MaintenanceRecord toEntity(MaintenanceRequest request, Complaint complaint, User worker) {
        if (request == null) return null;
        MaintenanceRecord record = new MaintenanceRecord();
        record.setComplaint(complaint);
        record.setWorker(worker);
        record.setNotes(request.getNotes());
        record.setStartedAt(LocalDateTime.now());
        record.setStatus("STARTED");
        return record;
    }

    public MaintenanceResponse toResponse(MaintenanceRecord record) {
        if (record == null) return null;
        return MaintenanceResponse.builder()
                .id(record.getId())
                .complaintId(record.getComplaint() != null ? record.getComplaint().getId() : null)
                .worker(userMapper.toResponse(record.getWorker()))
                .notes(record.getNotes())
                .startedAt(record.getStartedAt())
                .completedAt(record.getCompletedAt())
                .status(record.getStatus())
                .build();
    }

    public List<MaintenanceResponse> toResponseList(List<MaintenanceRecord> records) {
        if (records == null) return Collections.emptyList();
        return records.stream()
                .map(this::toResponse)
                .toList();
    }
}
