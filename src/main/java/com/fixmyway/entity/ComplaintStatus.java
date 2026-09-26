package com.fixmyway.entity;

public enum ComplaintStatus {
    PENDING,       // Registered, awaiting inspection/verification
    VERIFIED,      // Road damage verified by authorities
    ASSIGNED,      // Assigned to a maintenance worker
    IN_PROGRESS,   // Repair work in progress
    RESOLVED,      // Repair completed and resolved
    REJECTED       // Invalid or duplicate complaint
}
