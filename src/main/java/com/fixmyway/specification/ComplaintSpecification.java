package com.fixmyway.specification;

import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class ComplaintSpecification {

    private ComplaintSpecification() {}

    public static Specification<Complaint> withFilters(
            ComplaintStatus status,
            String severity,
            Long locationId,
            Long assignedWorkerId,
            Long reporterId
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (severity != null && !severity.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("severity")), severity.trim().toUpperCase()));
            }

            if (locationId != null) {
                predicates.add(cb.equal(root.get("location").get("id"), locationId));
            }

            if (assignedWorkerId != null) {
                predicates.add(cb.equal(root.get("assignedWorker").get("id"), assignedWorkerId));
            }

            if (reporterId != null) {
                predicates.add(cb.equal(root.get("reportedBy").get("id"), reporterId));
            }

            if (predicates.isEmpty()) {
                return cb.conjunction();
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
