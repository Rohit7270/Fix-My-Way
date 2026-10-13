package com.fixmyway.service;

import com.fixmyway.dto.request.MaintenanceRequest;
import com.fixmyway.dto.response.MaintenanceResponse;
import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import com.fixmyway.entity.MaintenanceRecord;
import com.fixmyway.entity.User;
import com.fixmyway.exception.ResourceNotFoundException;
import com.fixmyway.mapper.MaintenanceMapper;
import com.fixmyway.repository.MaintenanceRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fixmyway.entity.Role;
import com.fixmyway.security.SecurityUtils;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MaintenanceService {

    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final ComplaintService complaintService;
    private final UserService userService;
    private final MaintenanceMapper maintenanceMapper;
    private final SecurityUtils securityUtils;

    @Transactional
    public MaintenanceResponse start(MaintenanceRequest req) {
        log.info("Starting maintenance repair for complaint ID: {} by worker ID: {}", req.getComplaintId(), req.getWorkerId());
        
        if (securityUtils.getCurrentUser().isPresent()) {
            User current = securityUtils.getRequiredCurrentUser();
            if (!securityUtils.isAdmin()) {
                if (current.getRole() != Role.WORKER) {
                    throw new AccessDeniedException("Only workers and administrators can start maintenance");
                }
                if (!current.getId().equals(req.getWorkerId())) {
                    throw new AccessDeniedException("Workers cannot start repairs on behalf of other workers");
                }
            }
        }

        Complaint complaint = complaintService.findEntityById(req.getComplaintId());
        User worker = userService.findEntityById(req.getWorkerId());

        if (worker.getRole() != Role.WORKER) {
            throw new IllegalArgumentException("User ID " + req.getWorkerId() + " is not a registered WORKER");
        }

        if (complaint.getStatus() == ComplaintStatus.RESOLVED || complaint.getStatus() == ComplaintStatus.REJECTED) {
            throw new IllegalStateException("Cannot start maintenance on a " + complaint.getStatus() + " complaint");
        }
        if (complaint.getStatus() == ComplaintStatus.IN_PROGRESS) {
            throw new IllegalStateException("Maintenance is already in progress for complaint " + complaint.getId());
        }

        if (complaint.getAssignedWorker() == null) {
            throw new IllegalStateException("Complaint " + complaint.getId() + " is not assigned to any worker");
        }
        if (!complaint.getAssignedWorker().getId().equals(worker.getId())) {
            throw new AccessDeniedException("Complaint is assigned to a different worker");
        }

        if (maintenanceRecordRepository.existsByComplaint_Id(complaint.getId())) {
            throw new IllegalStateException("A maintenance record already exists for complaint " + complaint.getId());
        }

        MaintenanceRecord record = maintenanceMapper.toEntity(req, complaint, worker);
        record.setStartedAt(LocalDateTime.now());
        record.setStatus("STARTED");

        complaintService.updateStatus(complaint.getId(), ComplaintStatus.IN_PROGRESS);

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);
        log.info("Maintenance record created with ID: {}", saved.getId());
        return maintenanceMapper.toResponse(saved);
    }

    @Transactional
    public MaintenanceResponse complete(Long id, String notes) {
        log.info("Completing maintenance repair ID: {}", id);
        MaintenanceRecord record = findEntityById(id);

        if (securityUtils.getCurrentUser().isPresent() && !securityUtils.isAdmin()) {
            User current = securityUtils.getRequiredCurrentUser();
            if (!record.getWorker().getId().equals(current.getId())) {
                throw new AccessDeniedException("You are not authorized to complete another worker's maintenance repair");
            }
        }

        if ("COMPLETED".equalsIgnoreCase(record.getStatus()) || record.getCompletedAt() != null) {
            throw new IllegalStateException("Maintenance record " + id + " has already been completed");
        }

        Complaint complaint = record.getComplaint();
        if (complaint.getStatus() != ComplaintStatus.IN_PROGRESS) {
            throw new IllegalStateException("Cannot complete maintenance: complaint is in " + complaint.getStatus() + " status");
        }

        record.setCompletedAt(LocalDateTime.now());
        record.setStatus("COMPLETED");
        if (notes != null && !notes.isBlank()) {
            record.setNotes(notes);
        }
        complaintService.updateStatus(complaint.getId(), ComplaintStatus.RESOLVED);
        MaintenanceRecord saved = maintenanceRecordRepository.save(record);
        log.info("Maintenance record ID: {} marked as COMPLETED", id);
        return maintenanceMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public MaintenanceResponse getById(Long id) {
        MaintenanceRecord record = findEntityById(id);
        return maintenanceMapper.toResponse(record);
    }

    @Transactional(readOnly = true)
    public MaintenanceRecord findEntityById(Long id) {
        return maintenanceRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance record not found with id " + id));
    }

    @Transactional(readOnly = true)
    public MaintenanceResponse getByComplaint(Long complaintId) {
        MaintenanceRecord record = maintenanceRecordRepository.findByComplaint_Id(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("No maintenance record for complaint " + complaintId));
        return maintenanceMapper.toResponse(record);
    }

    @Transactional(readOnly = true)
    public List<MaintenanceResponse> getByWorker(Long workerId) {
        if (securityUtils.getCurrentUser().isPresent() && !securityUtils.isAdmin()) {
            User current = securityUtils.getRequiredCurrentUser();
            if (!current.getId().equals(workerId)) {
                throw new AccessDeniedException("You are not authorized to view another worker's maintenance records");
            }
        }
        return maintenanceMapper.toResponseList(maintenanceRecordRepository.findByWorker_Id(workerId));
    }

    @Transactional(readOnly = true)
    public List<MaintenanceResponse> getAll() {
        return maintenanceMapper.toResponseList(maintenanceRecordRepository.findAll());
    }
}
