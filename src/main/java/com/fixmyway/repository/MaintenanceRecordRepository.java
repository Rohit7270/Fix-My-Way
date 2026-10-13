package com.fixmyway.repository;

import com.fixmyway.entity.MaintenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, Long> {
    Optional<MaintenanceRecord> findByComplaint_Id(Long complaintId);
    List<MaintenanceRecord> findByWorker_Id(Long workerId);
    boolean existsByComplaint_Id(Long complaintId);
}
