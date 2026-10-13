package com.fixmyway;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import com.fixmyway.dto.request.ComplaintRequest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class PublicApiPrivacyTests {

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
    private User workerUser;
    private User citizenUser;
    private Location testLocation;
    private Complaint testComplaint;

    private String adminToken;
    private String workerToken;
    private String citizenToken;

    @BeforeEach
    void setUp() {
        maintenanceRecordRepository.deleteAll();
        complaintRepository.deleteAll();
        userRepository.deleteAll();
        locationRepository.deleteAll();

        // 1. Admin
        adminUser = new User();
        adminUser.setName("Admin Authority");
        adminUser.setEmail("admin-privacy@example.com");
        adminUser.setPhone("1112223333");
        adminUser.setPassword(passwordEncoder.encode("AdminPass123"));
        adminUser.setRole(Role.ADMIN);
        adminUser = userRepository.save(adminUser);
        UserDetails adminDetails = userDetailsService.loadUserByUsername(adminUser.getEmail());
        adminToken = jwtService.generateToken(adminDetails);

        // 2. Worker
        workerUser = new User();
        workerUser.setName("Field Engineer");
        workerUser.setEmail("worker-privacy@example.com");
        workerUser.setPhone("5556667777");
        workerUser.setPassword(passwordEncoder.encode("WorkerPass123"));
        workerUser.setRole(Role.WORKER);
        workerUser = userRepository.save(workerUser);
        UserDetails workerDetails = userDetailsService.loadUserByUsername(workerUser.getEmail());
        workerToken = jwtService.generateToken(workerDetails);

        // 3. Citizen
        citizenUser = new User();
        citizenUser.setName("Private Citizen");
        citizenUser.setEmail("citizen-privacy@example.com");
        citizenUser.setPhone("9998887777");
        citizenUser.setPassword(passwordEncoder.encode("CitizenPass123"));
        citizenUser.setRole(Role.CITIZEN);
        citizenUser = userRepository.save(citizenUser);
        UserDetails citizenDetails = userDetailsService.loadUserByUsername(citizenUser.getEmail());
        citizenToken = jwtService.generateToken(citizenDetails);

        // 4. Location
        testLocation = new Location();
        testLocation.setCity("Metropolis");
        testLocation.setArea("Downtown");
        testLocation.setLatitude(12.9716);
        testLocation.setLongitude(77.5946);
        testLocation = locationRepository.save(testLocation);

        // 5. Complaint with reporter and assigned worker
        testComplaint = Complaint.builder()
                .description("Severe road hazard")
                .status(ComplaintStatus.ASSIGNED)
                .severity("HIGH")
                .reportedBy(citizenUser)
                .location(testLocation)
                .assignedWorker(workerUser)
                .createdAt(LocalDateTime.now())
                .build();
        testComplaint = complaintRepository.save(testComplaint);
    }

    @Test
    @DisplayName("Unauthenticated caller on GET /api/complaints cannot retrieve reporter or worker private contact info")
    void testPublicComplaintsListingOmitsContactInfo() throws Exception {
        mockMvc.perform(get("/api/complaints"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                // Reporter: id and name are present
                .andExpect(jsonPath("$.data.content[0].reportedBy.id").value(citizenUser.getId()))
                .andExpect(jsonPath("$.data.content[0].reportedBy.name").value("Private Citizen"))
                // Reporter: sensitive PII properties MUST be absent
                .andExpect(jsonPath("$.data.content[0].reportedBy.email").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].reportedBy.phone").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].reportedBy.role").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].reportedBy.createdAt").doesNotExist())
                // Assigned Worker: id and name are present
                .andExpect(jsonPath("$.data.content[0].assignedWorker.id").value(workerUser.getId()))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.name").value("Field Engineer"))
                // Assigned Worker: sensitive PII properties MUST be absent
                .andExpect(jsonPath("$.data.content[0].assignedWorker.email").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].assignedWorker.phone").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].assignedWorker.role").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].assignedWorker.createdAt").doesNotExist());
    }

    @Test
    @DisplayName("Unauthenticated caller on GET /api/complaints/{id} cannot retrieve reporter or worker private contact info")
    void testSingleComplaintRetrievalOmitsContactInfo() throws Exception {
        mockMvc.perform(get("/api/complaints/" + testComplaint.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reportedBy.id").value(citizenUser.getId()))
                .andExpect(jsonPath("$.data.reportedBy.name").value("Private Citizen"))
                .andExpect(jsonPath("$.data.reportedBy.email").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.phone").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.role").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.createdAt").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.id").value(workerUser.getId()))
                .andExpect(jsonPath("$.data.assignedWorker.name").value("Field Engineer"))
                .andExpect(jsonPath("$.data.assignedWorker.email").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.phone").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.role").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.createdAt").doesNotExist());
    }

    @Test
    @DisplayName("Unauthenticated caller on GET /api/complaints/location/{id} cannot retrieve reporter or worker contact info")
    void testLocationComplaintsRetrievalOmitsContactInfo() throws Exception {
        mockMvc.perform(get("/api/complaints/location/" + testLocation.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.content[0].reportedBy.id").value(citizenUser.getId()))
                .andExpect(jsonPath("$.data.content[0].reportedBy.name").value("Private Citizen"))
                .andExpect(jsonPath("$.data.content[0].reportedBy.email").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].reportedBy.phone").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].reportedBy.role").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].reportedBy.createdAt").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].assignedWorker.id").value(workerUser.getId()))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.name").value("Field Engineer"))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.email").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].assignedWorker.phone").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].assignedWorker.role").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].assignedWorker.createdAt").doesNotExist());
    }

    @Test
    @DisplayName("Authorized citizen on GET /api/complaints/user/{id} sees own contact info, but assigned worker contact info is protected")
    void testAuthorizedCitizenViewsOwnRecordsWithPersonalContactInfo() throws Exception {
        mockMvc.perform(get("/api/complaints/user/" + citizenUser.getId())
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                // Own profile: full contact details are present
                .andExpect(jsonPath("$.data.content[0].reportedBy.id").value(citizenUser.getId()))
                .andExpect(jsonPath("$.data.content[0].reportedBy.name").value("Private Citizen"))
                .andExpect(jsonPath("$.data.content[0].reportedBy.email").value("citizen-privacy@example.com"))
                .andExpect(jsonPath("$.data.content[0].reportedBy.phone").value("9998887777"))
                .andExpect(jsonPath("$.data.content[0].reportedBy.role").value("CITIZEN"))
                // Worker profile: protected from the citizen
                .andExpect(jsonPath("$.data.content[0].assignedWorker.id").value(workerUser.getId()))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.name").value("Field Engineer"))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.email").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].assignedWorker.phone").doesNotExist());
    }

    @Test
    @DisplayName("Authorized worker on GET /api/complaints/worker/{id} sees own contact info, but citizen contact info is protected")
    void testAuthorizedWorkerViewsOwnRecordsWithWorkerContactInfo() throws Exception {
        mockMvc.perform(get("/api/complaints/worker/" + workerUser.getId())
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                // Worker's own profile: full contact details are present
                .andExpect(jsonPath("$.data.content[0].assignedWorker.id").value(workerUser.getId()))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.name").value("Field Engineer"))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.email").value("worker-privacy@example.com"))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.phone").value("5556667777"))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.role").value("WORKER"))
                // Reporter profile: citizen contact details are protected from the worker
                .andExpect(jsonPath("$.data.content[0].reportedBy.id").value(citizenUser.getId()))
                .andExpect(jsonPath("$.data.content[0].reportedBy.name").value("Private Citizen"))
                .andExpect(jsonPath("$.data.content[0].reportedBy.email").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].reportedBy.phone").doesNotExist());
    }

    @Test
    @DisplayName("Authorized admin retains full access to both citizen and worker contact details on authorized endpoints")
    void testAdminRetainsFullAccessOnAuthorizedEndpoints() throws Exception {
        // Admin querying user complaints
        mockMvc.perform(get("/api/complaints/user/" + citizenUser.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].reportedBy.email").value("citizen-privacy@example.com"))
                .andExpect(jsonPath("$.data.content[0].reportedBy.phone").value("9998887777"))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.email").value("worker-privacy@example.com"))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.phone").value("5556667777"));

        // Admin querying worker complaints
        mockMvc.perform(get("/api/complaints/worker/" + workerUser.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].reportedBy.email").value("citizen-privacy@example.com"))
                .andExpect(jsonPath("$.data.content[0].reportedBy.phone").value("9998887777"))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.email").value("worker-privacy@example.com"))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.phone").value("5556667777"));
    }

    @Test
    @DisplayName("JSON complaint registration response exposes only id and name, omitting sensitive PII")
    void testJsonComplaintCreationResponseOmitsPii() throws Exception {
        ComplaintRequest request = ComplaintRequest.builder()
                .locationId(testLocation.getId())
                .description("Pothole on Oak Street")
                .severity("HIGH")
                .build();

        mockMvc.perform(post("/api/complaints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                // reportedBy: only id and name present
                .andExpect(jsonPath("$.data.reportedBy.id").value(citizenUser.getId()))
                .andExpect(jsonPath("$.data.reportedBy.name").value("Private Citizen"))
                .andExpect(jsonPath("$.data.reportedBy.email").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.phone").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.role").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.createdAt").doesNotExist())
                // assignedWorker: absent / no PII
                .andExpect(jsonPath("$.data.assignedWorker.email").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.phone").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.role").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.createdAt").doesNotExist());
    }

    @Test
    @DisplayName("Multipart complaint registration response exposes only id and name, omitting sensitive PII")
    void testMultipartComplaintCreationResponseOmitsPii() throws Exception {
        // Valid JPEG header bytes (12 bytes with 0xFF, 0xD8, 0xFF magic bytes)
        byte[] validJpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01};
        MockMultipartFile imageFile = new MockMultipartFile(
                "image",
                "road-damage.jpg",
                "image/jpeg",
                validJpegBytes
        );

        mockMvc.perform(multipart("/api/complaints")
                        .file(imageFile)
                        .param("locationId", String.valueOf(testLocation.getId()))
                        .param("description", "Road damage with uploaded photo")
                        .param("severity", "MEDIUM")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                // reportedBy: only id and name present
                .andExpect(jsonPath("$.data.reportedBy.id").value(citizenUser.getId()))
                .andExpect(jsonPath("$.data.reportedBy.name").value("Private Citizen"))
                .andExpect(jsonPath("$.data.reportedBy.email").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.phone").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.role").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.createdAt").doesNotExist())
                // assignedWorker: absent / no PII
                .andExpect(jsonPath("$.data.assignedWorker.email").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.phone").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.role").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.createdAt").doesNotExist());
    }

    @Test
    @DisplayName("Citizen A cannot retrieve Citizen B's complaints via GET /api/complaints/user/{userId}")
    void testCrossCitizenAccessForbiddenAndReturnsNoComplaintData() throws Exception {
        // Create second citizen (Citizen B)
        User citizenB = new User();
        citizenB.setName("Citizen B");
        citizenB.setEmail("citizen-b@example.com");
        citizenB.setPhone("1231231234");
        citizenB.setPassword(passwordEncoder.encode("CitizenBPass123"));
        citizenB.setRole(Role.CITIZEN);
        citizenB = userRepository.save(citizenB);

        // Citizen A calls GET /api/complaints/user/{citizenB.id}
        mockMvc.perform(get("/api/complaints/user/" + citizenB.getId())
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.content").doesNotExist());
    }

    @Test
    @DisplayName("Authenticated admin calling GET /api/complaints/{id} receives sanitized user summaries")
    void testAuthenticatedAdminRetrievingSingleComplaintReceivesSanitizedSummary() throws Exception {
        mockMvc.perform(get("/api/complaints/" + testComplaint.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reportedBy.id").value(citizenUser.getId()))
                .andExpect(jsonPath("$.data.reportedBy.name").value("Private Citizen"))
                .andExpect(jsonPath("$.data.reportedBy.email").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.phone").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.role").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.createdAt").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.id").value(workerUser.getId()))
                .andExpect(jsonPath("$.data.assignedWorker.name").value("Field Engineer"))
                .andExpect(jsonPath("$.data.assignedWorker.email").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.phone").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.role").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.createdAt").doesNotExist());
    }

    @Test
    @DisplayName("Authenticated worker calling GET /api/complaints/{id} receives sanitized user summaries")
    void testAuthenticatedWorkerRetrievingSingleComplaintReceivesSanitizedSummary() throws Exception {
        mockMvc.perform(get("/api/complaints/" + testComplaint.getId())
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reportedBy.id").value(citizenUser.getId()))
                .andExpect(jsonPath("$.data.reportedBy.name").value("Private Citizen"))
                .andExpect(jsonPath("$.data.reportedBy.email").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.phone").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.role").doesNotExist())
                .andExpect(jsonPath("$.data.reportedBy.createdAt").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.id").value(workerUser.getId()))
                .andExpect(jsonPath("$.data.assignedWorker.name").value("Field Engineer"))
                .andExpect(jsonPath("$.data.assignedWorker.email").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.phone").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.role").doesNotExist())
                .andExpect(jsonPath("$.data.assignedWorker.createdAt").doesNotExist());
    }
}
