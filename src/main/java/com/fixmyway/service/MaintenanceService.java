package com.fixmyway.service;

import com.fixmyway.dto.request.MaintenanceRequest;
import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import com.fixmyway.entity.MaintenanceRecord;
import com.fixmyway.entity.User;
import com.fixmyway.exception.ResourceNotFoundException;
import com.fixmyway.repository.MaintenanceRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MaintenanceService {

    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final ComplaintService complaintService;
    private final UserService userService;

    public MaintenanceRecord start(MaintenanceRequest req) {
        Complaint complaint = complaintService.getById(req.getComplaintId());
        User worker = userService.getById(req.getWorkerId());

        MaintenanceRecord record = new MaintenanceRecord();
        record.setComplaint(complaint);
        record.setWorker(worker);
        record.setNotes(req.getNotes());
        record.setStartedAt(LocalDateTime.now());
        record.setStatus("STARTED");

        complaintService.assignWorker(complaint.getId(), worker.getId());
        complaintService.updateStatus(complaint.getId(), ComplaintStatus.IN_PROGRESS);

        return maintenanceRecordRepository.save(record);
    }

    public MaintenanceRecord complete(Long id, String notes) {
        MaintenanceRecord record = getById(id);
        record.setCompletedAt(LocalDateTime.now());
        record.setStatus("COMPLETED");
        if (notes != null) {
            record.setNotes(notes);
        }
        complaintService.updateStatus(record.getComplaint().getId(), ComplaintStatus.RESOLVED);
        return maintenanceRecordRepository.save(record);
    }

    public MaintenanceRecord getById(Long id) {
        return maintenanceRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance record not found with id " + id));
    }

    public MaintenanceRecord getByComplaint(Long complaintId) {
        return maintenanceRecordRepository.findByComplaint_Id(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("No maintenance record for complaint " + complaintId));
    }

    public List<MaintenanceRecord> getByWorker(Long workerId) {
        return maintenanceRecordRepository.findByWorker_Id(workerId);
    }

    public List<MaintenanceRecord> getAll() {
        return maintenanceRecordRepository.findAll();
    }
}
