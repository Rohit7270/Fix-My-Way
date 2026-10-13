package com.fixmyway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fixmyway.dto.request.AssignWorkerRequest;
import com.fixmyway.dto.request.MaintenanceRequest;
import com.fixmyway.dto.request.StatusUpdateRequest;
import com.fixmyway.entity.*;
import com.fixmyway.repository.ComplaintRepository;
import com.fixmyway.repository.LocationRepository;
import com.fixmyway.repository.MaintenanceRecordRepository;
import com.fixmyway.repository.UserRepository;
import com.fixmyway.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class ComplaintLifecycleAndMaintenanceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private ComplaintRepository complaintRepository;

    @Autowired
    private MaintenanceRecordRepository maintenanceRecordRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User adminUser;
    private User worker1User;
    private User worker2User;
    private User citizenUser;

    private String adminToken;
    private String worker1Token;
    private String worker2Token;
    private String citizenToken;

    private Location testLocation;

    @BeforeEach
    void setUp() {
        maintenanceRecordRepository.deleteAll();
        complaintRepository.deleteAll();
        userRepository.deleteAll();
        locationRepository.deleteAll();

        // 1. Admin
        adminUser = new User();
        adminUser.setName("Admin Manager");
        adminUser.setEmail("admin-lifecycle@example.com");
        adminUser.setPassword(passwordEncoder.encode("AdminPass123"));
        adminUser.setRole(Role.ADMIN);
        adminUser = userRepository.save(adminUser);
        UserDetails adminDetails = userDetailsService.loadUserByUsername(adminUser.getEmail());
        adminToken = jwtService.generateToken(adminDetails);

        // 2. Worker 1
        worker1User = new User();
        worker1User.setName("Worker 1");
        worker1User.setEmail("worker1-lifecycle@example.com");
        worker1User.setPassword(passwordEncoder.encode("WorkerPass123"));
        worker1User.setRole(Role.WORKER);
        worker1User = userRepository.save(worker1User);
        UserDetails w1Details = userDetailsService.loadUserByUsername(worker1User.getEmail());
        worker1Token = jwtService.generateToken(w1Details);

        // 3. Worker 2
        worker2User = new User();
        worker2User.setName("Worker 2");
        worker2User.setEmail("worker2-lifecycle@example.com");
        worker2User.setPassword(passwordEncoder.encode("WorkerPass123"));
        worker2User.setRole(Role.WORKER);
        worker2User = userRepository.save(worker2User);
        UserDetails w2Details = userDetailsService.loadUserByUsername(worker2User.getEmail());
        worker2Token = jwtService.generateToken(w2Details);

        // 4. Citizen
        citizenUser = new User();
        citizenUser.setName("Citizen User");
        citizenUser.setEmail("citizen-lifecycle@example.com");
        citizenUser.setPassword(passwordEncoder.encode("CitizenPass123"));
        citizenUser.setRole(Role.CITIZEN);
        citizenUser = userRepository.save(citizenUser);
        UserDetails cDetails = userDetailsService.loadUserByUsername(citizenUser.getEmail());
        citizenToken = jwtService.generateToken(cDetails);

        // 5. Location
        testLocation = new Location();
        testLocation.setCity("Test City");
        testLocation.setArea("Central Area");
        testLocation.setLatitude(17.3850);
        testLocation.setLongitude(78.4867);
        testLocation = locationRepository.save(testLocation);
    }

    private Complaint createComplaint(ComplaintStatus status, User assignedWorker) {
        Complaint c = Complaint.builder()
                .reportedBy(citizenUser)
                .location(testLocation)
                .description("Lifecycle test complaint")
                .status(status)
                .assignedWorker(assignedWorker)
                .severity("HIGH")
                .createdAt(LocalDateTime.now())
                .build();
        return complaintRepository.save(c);
    }

    @Test
    @DisplayName("Phase 2 - Test 1: Valid complaint status transitions along normal lifecycle")
    void test1_ValidComplaintStatusTransitions() throws Exception {
        Complaint complaint = createComplaint(ComplaintStatus.PENDING, null);

        // 1. Admin verifies complaint: PENDING -> VERIFIED
        StatusUpdateRequest verifyReq = new StatusUpdateRequest();
        verifyReq.setStatus(ComplaintStatus.VERIFIED);
        mockMvc.perform(put("/api/complaints/" + complaint.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VERIFIED"));

        // 2. Admin assigns worker: VERIFIED -> ASSIGNED
        AssignWorkerRequest assignReq = new AssignWorkerRequest();
        assignReq.setWorkerId(worker1User.getId());
        mockMvc.perform(put("/api/complaints/" + complaint.getId() + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assignReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.data.assignedWorker.id").value(worker1User.getId()));

        // 3. Worker 1 starts maintenance: ASSIGNED -> IN_PROGRESS
        MaintenanceRequest startReq = new MaintenanceRequest();
        startReq.setComplaintId(complaint.getId());
        startReq.setWorkerId(worker1User.getId());
        startReq.setNotes("Repair crew dispatched");
        String maintRes = mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("STARTED"))
                .andReturn().getResponse().getContentAsString();

        Long maintId = objectMapper.readTree(maintRes).path("data").path("id").asLong();

        // Verify complaint status in DB is IN_PROGRESS
        Complaint inProg = complaintRepository.findById(complaint.getId()).orElseThrow();
        assertEquals(ComplaintStatus.IN_PROGRESS, inProg.getStatus());

        // 4. Worker 1 completes maintenance: IN_PROGRESS -> RESOLVED
        mockMvc.perform(put("/api/maintenance/" + maintId + "/complete")
                        .header("Authorization", "Bearer " + worker1Token)
                        .param("notes", "Patch completed and cured"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        Complaint resolved = complaintRepository.findById(complaint.getId()).orElseThrow();
        assertEquals(ComplaintStatus.RESOLVED, resolved.getStatus());
    }

    @Test
    @DisplayName("Phase 2 - Test 2: Invalid transitions from terminal states (RESOLVED, REJECTED)")
    void test2_InvalidTransitionsFromTerminalStatesRejected() throws Exception {
        Complaint resolved = createComplaint(ComplaintStatus.RESOLVED, worker1User);
        Complaint rejected = createComplaint(ComplaintStatus.REJECTED, null);

        // Attempting to reopen RESOLVED complaint to PENDING -> 409 Conflict
        StatusUpdateRequest reopenReq = new StatusUpdateRequest();
        reopenReq.setStatus(ComplaintStatus.PENDING);
        mockMvc.perform(put("/api/complaints/" + resolved.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reopenReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Attempting to transition REJECTED complaint to VERIFIED -> 409 Conflict
        StatusUpdateRequest verifyReq = new StatusUpdateRequest();
        verifyReq.setStatus(ComplaintStatus.VERIFIED);
        mockMvc.perform(put("/api/complaints/" + rejected.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Attempting to assign worker to RESOLVED complaint -> 409 Conflict
        AssignWorkerRequest assignReq = new AssignWorkerRequest();
        assignReq.setWorkerId(worker1User.getId());
        mockMvc.perform(put("/api/complaints/" + resolved.getId() + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assignReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Attempting to assign worker to REJECTED complaint -> 409 Conflict
        mockMvc.perform(put("/api/complaints/" + rejected.getId() + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assignReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("Phase 2 - Test 3: Attempted status changes that bypass the intended workflow")
    void test3_AttemptedStatusChangesBypassingWorkflowRejected() throws Exception {
        Complaint pending = createComplaint(ComplaintStatus.PENDING, null);

        // 1. Direct jump from PENDING to IN_PROGRESS via /status -> 409 Conflict
        StatusUpdateRequest inProgReq = new StatusUpdateRequest();
        inProgReq.setStatus(ComplaintStatus.IN_PROGRESS);
        mockMvc.perform(put("/api/complaints/" + pending.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inProgReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 2. Direct jump from PENDING to RESOLVED via /status -> 409 Conflict
        StatusUpdateRequest resolveReq = new StatusUpdateRequest();
        resolveReq.setStatus(ComplaintStatus.RESOLVED);
        mockMvc.perform(put("/api/complaints/" + pending.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resolveReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 3. Attempting to set ASSIGNED via general /status endpoint instead of /assign -> 409 Conflict
        StatusUpdateRequest assignReq = new StatusUpdateRequest();
        assignReq.setStatus(ComplaintStatus.ASSIGNED);
        mockMvc.perform(put("/api/complaints/" + pending.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assignReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("Phase 2 - Test 4: Assignment to non-existent user or non-worker")
    void test4_AssignmentToNonExistentUserOrNonWorkerRejected() throws Exception {
        Complaint pending = createComplaint(ComplaintStatus.PENDING, null);

        // 1. Assign to non-existent user ID 99999 -> 404 Not Found
        AssignWorkerRequest nonExistentReq = new AssignWorkerRequest();
        nonExistentReq.setWorkerId(99999L);
        mockMvc.perform(put("/api/complaints/" + pending.getId() + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(nonExistentReq)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // 2. Assign to a citizen (not a WORKER) -> 400 Bad Request
        AssignWorkerRequest citizenReq = new AssignWorkerRequest();
        citizenReq.setWorkerId(citizenUser.getId());
        mockMvc.perform(put("/api/complaints/" + pending.getId() + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(citizenReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("Phase 2 - Test 5: Different worker attempting to start or complete another worker's maintenance")
    void test5_DifferentWorkerAttemptingStartOrCompleteRejected() throws Exception {
        Complaint assigned = createComplaint(ComplaintStatus.ASSIGNED, worker1User);

        // Worker 2 attempts to start maintenance on Worker 1's complaint -> 403 Forbidden
        MaintenanceRequest startReq = new MaintenanceRequest();
        startReq.setComplaintId(assigned.getId());
        startReq.setWorkerId(worker2User.getId());

        mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Worker 1 starts maintenance legitimately -> 201 Created
        startReq.setWorkerId(worker1User.getId());
        String res = mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long maintId = objectMapper.readTree(res).path("data").path("id").asLong();

        // Worker 2 attempts to complete Worker 1's maintenance -> 403 Forbidden
        mockMvc.perform(put("/api/maintenance/" + maintId + "/complete")
                        .header("Authorization", "Bearer " + worker2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("Phase 2 - Test 6: Starting maintenance twice for the same complaint is rejected")
    void test6_StartingMaintenanceTwiceRejected() throws Exception {
        Complaint assigned = createComplaint(ComplaintStatus.ASSIGNED, worker1User);

        MaintenanceRequest startReq = new MaintenanceRequest();
        startReq.setComplaintId(assigned.getId());
        startReq.setWorkerId(worker1User.getId());

        // First start -> 201 Created
        mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated());

        // Second start on same complaint -> 409 Conflict
        mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Prove only 1 maintenance record exists
        assertTrue(maintenanceRecordRepository.findByComplaint_Id(assigned.getId()).isPresent());
        assertEquals(1, maintenanceRecordRepository.findAll().size());
    }

    @Test
    @DisplayName("Phase 2 - Test 7: Completing maintenance when no active record exists")
    void test7_CompletingMaintenanceWhenNoRecordExists() throws Exception {
        // ID 99999 does not exist -> 404 Not Found
        mockMvc.perform(put("/api/maintenance/99999/complete")
                        .header("Authorization", "Bearer " + worker1Token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("Phase 2 - Test 8: Completing maintenance twice without changing original completion timestamp")
    void test8_CompletingMaintenanceTwicePreservesTimestamp() throws Exception {
        Complaint assigned = createComplaint(ComplaintStatus.ASSIGNED, worker1User);

        MaintenanceRequest startReq = new MaintenanceRequest();
        startReq.setComplaintId(assigned.getId());
        startReq.setWorkerId(worker1User.getId());

        String res = mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long maintId = objectMapper.readTree(res).path("data").path("id").asLong();

        // First completion -> 200 OK
        mockMvc.perform(put("/api/maintenance/" + maintId + "/complete")
                        .header("Authorization", "Bearer " + worker1Token)
                        .param("notes", "First repair notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        MaintenanceRecord firstSaved = maintenanceRecordRepository.findById(maintId).orElseThrow();
        LocalDateTime originalCompletedAt = firstSaved.getCompletedAt();
        assertNotNull(originalCompletedAt);
        assertEquals("First repair notes", firstSaved.getNotes());

        // Second completion attempt -> 409 Conflict
        mockMvc.perform(put("/api/maintenance/" + maintId + "/complete")
                        .header("Authorization", "Bearer " + worker1Token)
                        .param("notes", "Second overwritten notes"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Verify original timestamp and notes are completely preserved
        MaintenanceRecord afterSecondAttempt = maintenanceRecordRepository.findById(maintId).orElseThrow();
        assertEquals(originalCompletedAt, afterSecondAttempt.getCompletedAt());
        assertEquals("First repair notes", afterSecondAttempt.getNotes());
    }

    @Test
    @DisplayName("Phase 2 - Test 9: Attempting maintenance on rejected, resolved, or unassigned complaints")
    void test9_AttemptingMaintenanceOnRejectedOrResolvedComplaints() throws Exception {
        Complaint rejected = createComplaint(ComplaintStatus.REJECTED, worker1User);
        Complaint resolved = createComplaint(ComplaintStatus.RESOLVED, worker1User);
        Complaint unassigned = createComplaint(ComplaintStatus.PENDING, null);

        // 1. Starting on REJECTED complaint -> 409 Conflict
        MaintenanceRequest startRejected = new MaintenanceRequest();
        startRejected.setComplaintId(rejected.getId());
        startRejected.setWorkerId(worker1User.getId());
        mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startRejected)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 2. Starting on RESOLVED complaint -> 409 Conflict
        MaintenanceRequest startResolved = new MaintenanceRequest();
        startResolved.setComplaintId(resolved.getId());
        startResolved.setWorkerId(worker1User.getId());
        mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startResolved)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 3. Starting on unassigned complaint -> 409 Conflict
        MaintenanceRequest startUnassigned = new MaintenanceRequest();
        startUnassigned.setComplaintId(unassigned.getId());
        startUnassigned.setWorkerId(worker1User.getId());
        mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startUnassigned)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("Phase 2 - Test 10: Transactional consistency between maintenance and complaint updates")
    void test10_TransactionalConsistencyBetweenMaintenanceAndComplaint() throws Exception {
        Complaint assigned = createComplaint(ComplaintStatus.ASSIGNED, worker1User);

        // When maintenance starts, both record and complaint update atomically
        MaintenanceRequest startReq = new MaintenanceRequest();
        startReq.setComplaintId(assigned.getId());
        startReq.setWorkerId(worker1User.getId());
        startReq.setNotes("Starting repair work");

        String res = mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long maintId = objectMapper.readTree(res).path("data").path("id").asLong();

        Complaint inProgComplaint = complaintRepository.findById(assigned.getId()).orElseThrow();
        MaintenanceRecord startedRecord = maintenanceRecordRepository.findById(maintId).orElseThrow();

        assertEquals(ComplaintStatus.IN_PROGRESS, inProgComplaint.getStatus());
        assertEquals("STARTED", startedRecord.getStatus());
        assertEquals(worker1User.getId(), startedRecord.getWorker().getId());

        // When maintenance completes, both record and complaint update atomically to RESOLVED and COMPLETED
        mockMvc.perform(put("/api/maintenance/" + maintId + "/complete")
                        .header("Authorization", "Bearer " + worker1Token)
                        .param("notes", "Repair successfully completed"))
                .andExpect(status().isOk());

        Complaint resolvedComplaint = complaintRepository.findById(assigned.getId()).orElseThrow();
        MaintenanceRecord completedRecord = maintenanceRecordRepository.findById(maintId).orElseThrow();

        assertEquals(ComplaintStatus.RESOLVED, resolvedComplaint.getStatus());
        assertEquals("COMPLETED", completedRecord.getStatus());
        assertNotNull(completedRecord.getCompletedAt());
    }
}
