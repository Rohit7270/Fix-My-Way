package com.fixmyway.mapper;

import com.fixmyway.dto.request.ComplaintRequest;
import com.fixmyway.dto.response.ComplaintResponse;
import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import com.fixmyway.entity.Location;
import com.fixmyway.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ComplaintMapper {

    private final UserMapper userMapper;
    private final LocationMapper locationMapper;

    public Complaint toEntity(ComplaintRequest request, User reporter, Location location) {
        if (request == null) return null;
        return toEntity(request.getDescription(), request.getSeverity(), request.getImageUrl(), reporter, location);
    }

    public Complaint toEntity(String description, String severity, String imageUrl, User reporter, Location location) {
        return Complaint.builder()
                .description(description)
                .imageUrl(imageUrl)
                .reportedBy(reporter)
                .location(location)
                .severity(severity != null ? severity.toUpperCase() : "MEDIUM")
                .status(ComplaintStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
    }

    public ComplaintResponse toResponse(Complaint complaint) {
        return toAuthorizedResponse(complaint, false, false);
    }

    public ComplaintResponse toAuthorizedResponse(Complaint complaint, boolean fullReporter, boolean fullWorker) {
        if (complaint == null) return null;
        return ComplaintResponse.builder()
                .id(complaint.getId())
                .description(complaint.getDescription())
                .imageUrl(complaint.getImageUrl())
                .status(complaint.getStatus())
                .severity(complaint.getSeverity())
                .reportedBy(fullReporter ? userMapper.toResponse(complaint.getReportedBy()) : userMapper.toSummaryResponse(complaint.getReportedBy()))
                .location(locationMapper.toResponse(complaint.getLocation()))
                .assignedWorker(fullWorker ? userMapper.toResponse(complaint.getAssignedWorker()) : userMapper.toSummaryResponse(complaint.getAssignedWorker()))
                .createdAt(complaint.getCreatedAt())
                .updatedAt(complaint.getUpdatedAt())
                .build();
    }

    public List<ComplaintResponse> toResponseList(List<Complaint> complaints) {
        if (complaints == null) return Collections.emptyList();
        return complaints.stream()
                .map(this::toResponse)
                .toList();
    }
}
