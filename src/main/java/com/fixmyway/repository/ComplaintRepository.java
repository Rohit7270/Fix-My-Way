package com.fixmyway.repository;

import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findByReportedBy_Id(Long userId);
    List<Complaint> findByLocation_Id(Long locationId);
    List<Complaint> findByStatus(ComplaintStatus status);
    List<Complaint> findByAssignedWorker_Id(Long workerId);
}
