package com.fixmyway.mapper;

import com.fixmyway.dto.request.ComplaintRequest;
import com.fixmyway.dto.response.ComplaintResponse;
import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import com.fixmyway.entity.Location;
import com.fixmyway.entity.Role;
import com.fixmyway.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ComplaintMapperTest {

    private ComplaintMapper complaintMapper;
    private UserMapper userMapper;
    private LocationMapper locationMapper;

    @BeforeEach
    void setUp() {
        userMapper = new UserMapper();
        locationMapper = new LocationMapper();
        complaintMapper = new ComplaintMapper(userMapper, locationMapper);
    }

    @Test
    @DisplayName("Maps ComplaintRequest to Complaint entity correctly")
    void testToEntity() {
        ComplaintRequest req = ComplaintRequest.builder()
                .reporterId(1L)
                .locationId(2L)
                .description("Damaged guardrail")
                .severity("MEDIUM")
                .build();

        User reporter = new User();
        reporter.setId(1L);

        Location location = new Location();
        location.setId(2L);

        Complaint complaint = complaintMapper.toEntity(req, reporter, location);

        assertNotNull(complaint);
        assertEquals("Damaged guardrail", complaint.getDescription());
        assertEquals("MEDIUM", complaint.getSeverity());
        assertEquals(ComplaintStatus.PENDING, complaint.getStatus());
        assertEquals(1L, complaint.getReportedBy().getId());
        assertEquals(2L, complaint.getLocation().getId());
    }

    @Test
    @DisplayName("Maps Complaint entity to ComplaintResponse DTO correctly")
    void testToResponse() {
        User user = new User();
        user.setId(5L);
        user.setName("Jane Worker");
        user.setRole(Role.WORKER);

        Location loc = new Location();
        loc.setId(12L);
        loc.setCity("Seattle");

        Complaint complaint = Complaint.builder()
                .id(99L)
                .description("Pothole")
                .status(ComplaintStatus.ASSIGNED)
                .severity("HIGH")
                .reportedBy(user)
                .location(loc)
                .build();

        ComplaintResponse response = complaintMapper.toResponse(complaint);

        assertNotNull(response);
        assertEquals(99L, response.getId());
        assertEquals(ComplaintStatus.ASSIGNED, response.getStatus());
        assertEquals("Jane Worker", response.getReportedBy().getName());
        assertEquals("Seattle", response.getLocation().getCity());
    }

    @Test
    @DisplayName("Maps to authorized response with full or summary user profiles based on authorization flags")
    void testToAuthorizedResponse() {
        User reporter = new User();
        reporter.setId(1L);
        reporter.setName("Reporter Alice");
        reporter.setEmail("alice@example.com");
        reporter.setPhone("1234567890");

        User worker = new User();
        worker.setId(2L);
        worker.setName("Worker Bob");
        worker.setEmail("bob@example.com");
        worker.setPhone("9876543210");

        Complaint complaint = Complaint.builder()
                .id(1L)
                .description("Pothole")
                .reportedBy(reporter)
                .assignedWorker(worker)
                .build();

        // 1. Citizen viewing own complaint: full reporter, summary worker
        ComplaintResponse citizenView = complaintMapper.toAuthorizedResponse(complaint, true, false);
        assertEquals("Reporter Alice", citizenView.getReportedBy().getName());
        assertTrue(citizenView.getReportedBy() instanceof com.fixmyway.dto.response.UserResponse);
        assertEquals("alice@example.com", ((com.fixmyway.dto.response.UserResponse) citizenView.getReportedBy()).getEmail());
        assertEquals("Worker Bob", citizenView.getAssignedWorker().getName());
        assertFalse(citizenView.getAssignedWorker() instanceof com.fixmyway.dto.response.UserResponse);

        // 2. Admin viewing complaint: full reporter, full worker
        ComplaintResponse adminView = complaintMapper.toAuthorizedResponse(complaint, true, true);
        assertTrue(adminView.getReportedBy() instanceof com.fixmyway.dto.response.UserResponse);
        assertTrue(adminView.getAssignedWorker() instanceof com.fixmyway.dto.response.UserResponse);
        assertEquals("bob@example.com", ((com.fixmyway.dto.response.UserResponse) adminView.getAssignedWorker()).getEmail());
    }
}
