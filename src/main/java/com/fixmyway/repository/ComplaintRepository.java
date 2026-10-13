package com.fixmyway.repository;

import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long>, JpaSpecificationExecutor<Complaint> {
    List<Complaint> findByReportedBy_Id(Long userId);
    Page<Complaint> findByReportedBy_Id(Long userId, Pageable pageable);

    List<Complaint> findByLocation_Id(Long locationId);
    Page<Complaint> findByLocation_Id(Long locationId, Pageable pageable);

    List<Complaint> findByStatus(ComplaintStatus status);
    Page<Complaint> findByStatus(ComplaintStatus status, Pageable pageable);

    List<Complaint> findByAssignedWorker_Id(Long workerId);
    Page<Complaint> findByAssignedWorker_Id(Long workerId, Pageable pageable);
}