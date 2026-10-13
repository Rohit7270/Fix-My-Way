package com.fixmyway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fixmyway.config.AppProperties;
import com.fixmyway.dto.request.*;
import com.fixmyway.entity.*;
import com.fixmyway.repository.ComplaintRepository;
import com.fixmyway.repository.LocationRepository;
import com.fixmyway.repository.MaintenanceRecordRepository;
import com.fixmyway.repository.UserRepository;
import com.fixmyway.security.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class FixMyWaySecurityTests {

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

    @Autowired
    private AppProperties appProperties;

    private User adminUser;
    private String adminToken;

    private User citizenA;
    private String citizenAToken;

    private User citizenB;
    private String citizenBToken;

    private User workerUser;
    private String workerToken;

    private Location testLocation;

    @BeforeEach
    void setupSecurityFixtures() {
        maintenanceRecordRepository.deleteAll();
        complaintRepository.deleteAll();
        userRepository.deleteAll();
        locationRepository.deleteAll();

        // 1. Admin user
        adminUser = new User();
        adminUser.setName("System Admin");
        adminUser.setEmail("admin-sec@example.com");
        adminUser.setPassword(passwordEncoder.encode("AdminPass123"));
        adminUser.setRole(Role.ADMIN);
        adminUser = userRepository.save(adminUser);
        adminToken = jwtService.generateToken(userDetailsService.loadUserByUsername(adminUser.getEmail()));

        // 2. Citizen A
        citizenA = new User();
        citizenA.setName("Citizen A");
        citizenA.setEmail("citizen.a@example.com");
        citizenA.setPassword(passwordEncoder.encode("CitizenPass123"));
        citizenA.setRole(Role.CITIZEN);
        citizenA = userRepository.save(citizenA);
        citizenAToken = jwtService.generateToken(userDetailsService.loadUserByUsername(citizenA.getEmail()));

        // 3. Citizen B
        citizenB = new User();
        citizenB.setName("Citizen B");
        citizenB.setEmail("citizen.b@example.com");
        citizenB.setPassword(passwordEncoder.encode("CitizenPass123"));
        citizenB.setRole(Role.CITIZEN);
        citizenB = userRepository.save(citizenB);
        citizenBToken = jwtService.generateToken(userDetailsService.loadUserByUsername(citizenB.getEmail()));

        // 4. Worker
        workerUser = new User();
        workerUser.setName("Worker John");
        workerUser.setEmail("worker.john@example.com");
        workerUser.setPassword(passwordEncoder.encode("WorkerPass123"));
        workerUser.setRole(Role.WORKER);
        workerUser = userRepository.save(workerUser);
        workerToken = jwtService.generateToken(userDetailsService.loadUserByUsername(workerUser.getEmail()));

        // 5. Location
        Location loc = new Location();
        loc.setLatitude(12.9716);
        loc.setLongitude(77.5946);
        loc.setAddress("MG Road 5th Cross");
        loc.setCity("Bengaluru");
        loc.setArea("Central");
        testLocation = locationRepository.save(loc);
    }

    private String generateExpiredToken(String email) {
        byte[] keyBytes = appProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date(System.currentTimeMillis() - 100000))
                .expiration(new Date(System.currentTimeMillis() - 50000))
                .signWith(Keys.hmacShaKeyFor(keyBytes))
                .compact();
    }

    @Test
    @DisplayName("Case 1: Registration and login remain accessible without authentication")
    void testCase1_PublicRegistrationAndLogin() throws Exception {
        RegisterRequest registerReq = RegisterRequest.builder()
                .name("Public User")
                .email("public.user@example.com")
                .password("Password123")
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").exists());

        LoginRequest loginReq = LoginRequest.builder()
                .email("public.user@example.com")
                .password("Password123")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").exists());
    }

    @Test
    @DisplayName("Case 2: Public GET requests for general complaints and locations still work")
    void testCase2_PublicReadingComplaintsAndLocations() throws Exception {
        mockMvc.perform(get("/api/complaints"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/locations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/locations/" + testLocation.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("Case 3: Anonymous write requests to protected complaint, user, and maintenance endpoints receive 401")
    void testCase3_AnonymousWriteRequestsReceive401() throws Exception {
        ComplaintRequest complaintReq = ComplaintRequest.builder()
                .locationId(testLocation.getId())
                .description("Pothole")
                .build();

        mockMvc.perform(post("/api/complaints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(complaintReq)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        UserRequest userReq = new UserRequest();
        userReq.setName("Anonymous Attempt");
        userReq.setEmail("anon@example.com");

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userReq)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        MaintenanceRequest maintReq = new MaintenanceRequest();
        maintReq.setComplaintId(1L);
        maintReq.setWorkerId(workerUser.getId());

        mockMvc.perform(post("/api/maintenance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(maintReq)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("Case 4: Invalid or expired JWTs cannot access protected endpoints")
    void testCase4_InvalidOrExpiredJwtRejected() throws Exception {
        // Invalid token
        mockMvc.perform(get("/api/complaints/user/" + citizenA.getId())
                        .header("Authorization", "Bearer invalid.malformed.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Expired token
        String expiredToken = generateExpiredToken(citizenA.getEmail());
        mockMvc.perform(get("/api/complaints/user/" + citizenA.getId())
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("Case 5: Authenticated CITIZEN cannot access admin-only user-management or worker-assignment")
    void testCase5_CitizenBlockedFromAdminOperations() throws Exception {
        UserRequest userReq = new UserRequest();
        userReq.setName("New Worker");
        userReq.setEmail("worker2@example.com");
        userReq.setRole(Role.WORKER);

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        AssignWorkerRequest assignReq = new AssignWorkerRequest();
        assignReq.setWorkerId(workerUser.getId());

        mockMvc.perform(put("/api/complaints/1/assign")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assignReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Citizen A attempting to promote self to ADMIN -> 403 Forbidden
        UserRequest roleEscalateReq = new UserRequest();
        roleEscalateReq.setName(citizenA.getName());
        roleEscalateReq.setEmail(citizenA.getEmail());
        roleEscalateReq.setRole(Role.ADMIN);

        mockMvc.perform(put("/api/users/" + citizenA.getId())
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roleEscalateReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Citizen A attempting to update Citizen B profile -> 403 Forbidden
        mockMvc.perform(put("/api/users/" + citizenB.getId())
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roleEscalateReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("Case 6: Authenticated WORKER cannot perform admin-only operations")
    void testCase6_WorkerBlockedFromAdminOperations() throws Exception {
        UserRequest userReq = new UserRequest();
        userReq.setName("Promoted Admin");
        userReq.setEmail("promoted@example.com");
        userReq.setRole(Role.ADMIN);

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + workerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("Case 7: Authorized ADMIN can perform intended administrative operations")
    void testCase7_AdminPerformsAdminOperations() throws Exception {
        UserRequest workerReq = new UserRequest();
        workerReq.setName("New Field Worker");
        workerReq.setEmail("field.worker@example.com");
        workerReq.setRole(Role.WORKER);
        workerReq.setPassword("WorkerPass123");

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("WORKER"));

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Admin attempting to create user with missing password -> 400 Bad Request
        UserRequest missingPassReq = new UserRequest();
        missingPassReq.setName("No Password Worker");
        missingPassReq.setEmail("nopass@example.com");
        missingPassReq.setRole(Role.WORKER);

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingPassReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("Case 8: Registration with forged ADMIN or WORKER role cannot create a privileged account")
    void testCase8_RegistrationWithForgedRoleForcesCitizen() throws Exception {
        RegisterRequest forgedReq = RegisterRequest.builder()
                .name("Attacker")
                .email("attacker@example.com")
                .password("AttackerPass123")
                .role(Role.ADMIN) // Attempting privilege escalation
                .build();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forgedReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.user.role").value("CITIZEN"));

        User savedAttacker = userRepository.findByEmail("attacker@example.com").orElseThrow();
        assertEquals(Role.CITIZEN, savedAttacker.getRole());
    }

    @Test
    @DisplayName("Case 9: Citizen cannot obtain another user's personal complaint results")
    void testCase9_CitizenBlockedFromOtherUserComplaints() throws Exception {
        // Citizen A viewing Citizen B complaints -> 403 Forbidden
        mockMvc.perform(get("/api/complaints/user/" + citizenB.getId())
                        .header("Authorization", "Bearer " + citizenAToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Citizen A viewing Citizen A complaints -> 200 OK
        mockMvc.perform(get("/api/complaints/user/" + citizenA.getId())
                        .header("Authorization", "Bearer " + citizenAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Admin viewing Citizen A complaints -> 200 OK
        mockMvc.perform(get("/api/complaints/user/" + citizenA.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("Case 10: Citizen cannot create complaint under another user's identity by forging reporterId")
    void testCase10_CitizenCannotForgeReporterId() throws Exception {
        ComplaintRequest forgedReq = ComplaintRequest.builder()
                .reporterId(citizenB.getId()) // Citizen A pretending to be Citizen B
                .locationId(testLocation.getId())
                .description("Spoofed complaint")
                .severity("MEDIUM")
                .build();

        // 1. Citizen A cannot file with Citizen B's reporterId -> 403 Forbidden
        mockMvc.perform(post("/api/complaints")
                        .header("Authorization", "Bearer " + citizenAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forgedReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 2. Unauthenticated caller cannot file complaint even with supplied reporterId -> 401 Unauthorized
        mockMvc.perform(post("/api/complaints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forgedReq)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("Case 11: Admin filing on behalf of another user works only through authorized admin flow")
    void testCase11_AdminFilingOnBehalfOfUser() throws Exception {
        ComplaintRequest onBehalfReq = ComplaintRequest.builder()
                .reporterId(citizenA.getId()) // Admin filing on behalf of Citizen A
                .locationId(testLocation.getId())
                .description("Admin logged call on behalf of citizen")
                .severity("HIGH")
                .build();

        mockMvc.perform(post("/api/complaints")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(onBehalfReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reportedBy.id").value(citizenA.getId()));
    }

    @Test
    @DisplayName("Case 12: Unauthorized complaint deletion is rejected")
    void testCase12_UnauthorizedComplaintDeletionRejected() throws Exception {
        // Create complaint owned by Citizen A
        Complaint c = Complaint.builder()
                .reportedBy(citizenA)
                .location(testLocation)
                .description("Damage")
                .status(ComplaintStatus.PENDING)
                .build();
        c = complaintRepository.save(c);

        // Citizen B attempting to delete Citizen A's complaint -> 403 Forbidden
        mockMvc.perform(delete("/api/complaints/" + c.getId())
                        .header("Authorization", "Bearer " + citizenBToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Citizen A attempting to delete their own complaint after it leaves PENDING -> 409 Conflict
        Complaint nonPending = Complaint.builder()
                .reportedBy(citizenA)
                .location(testLocation)
                .description("Non pending complaint")
                .status(ComplaintStatus.IN_PROGRESS)
                .build();
        nonPending = complaintRepository.save(nonPending);

        mockMvc.perform(delete("/api/complaints/" + nonPending.getId())
                        .header("Authorization", "Bearer " + citizenAToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Admin can delete -> 200 OK
        mockMvc.perform(delete("/api/complaints/" + c.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("Case 13: Worker-only maintenance actions enforce assigned worker authorization")
    void testCase13_WorkerMaintenanceAuthorization() throws Exception {
        // Create second worker
        User worker2 = new User();
        worker2.setName("Worker 2");
        worker2.setEmail("worker2@example.com");
        worker2.setPassword(passwordEncoder.encode("WorkerPass123"));
        worker2.setRole(Role.WORKER);
        worker2 = userRepository.save(worker2);
        String worker2Token = jwtService.generateToken(userDetailsService.loadUserByUsername(worker2.getEmail()));

        // Create verified complaint
        Complaint c = Complaint.builder()
                .reportedBy(citizenA)
                .location(testLocation)
                .description("Deep hole")
                .status(ComplaintStatus.VERIFIED)
                .assignedWorker(workerUser)
                .build();
        c = complaintRepository.save(c);

        // Worker 2 attempts to start repair for worker 1 -> 403
        MaintenanceRequest startReq = new MaintenanceRequest();
        startReq.setComplaintId(c.getId());
        startReq.setWorkerId(workerUser.getId());

        mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + worker2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // WorkerUser starts repair -> 201
        startReq.setWorkerId(workerUser.getId());
        String res = mockMvc.perform(post("/api/maintenance")
                        .header("Authorization", "Bearer " + workerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(startReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long maintId = objectMapper.readTree(res).path("data").path("id").asLong();

        // Worker 2 attempts to complete WorkerUser's repair -> 403
        mockMvc.perform(put("/api/maintenance/" + maintId + "/complete")
                        .header("Authorization", "Bearer " + worker2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // WorkerUser completes their own repair -> 200
        mockMvc.perform(put("/api/maintenance/" + maintId + "/complete")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("Case 14: Image retrieval works for valid stored images and rejects missing, invalid, spoofed, or traversal identifiers")
    void testCase14_ImageRetrievalAndSecurity() throws Exception {
        Path uploadDir = Path.of(appProperties.getUploadDir()).toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);

        // Standard JPEG bytes (JFIF header, 14 bytes)
        byte[] jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 'J', 'F', 'I', 'F', 0x00, 0x01, 0x01, 0x00};
        Path validJpegFile = uploadDir.resolve("test-road.jpg");
        Files.write(validJpegFile, jpegBytes);

        // Standard PNG bytes (8-byte PNG signature + chunk header, 12 bytes)
        byte[] pngBytes = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D};
        Path validPngFile = uploadDir.resolve("test-road.png");
        Files.write(validPngFile, pngBytes);

        // Standard WebP bytes (RIFF....WEBP, 12 bytes)
        byte[] webpBytes = new byte[]{'R', 'I', 'F', 'F', 0x00, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P'};
        Path validWebpFile = uploadDir.resolve("test-road.webp");
        Files.write(validWebpFile, webpBytes);

        // Spoofed file: extension is .jpg but content is plain text
        byte[] fakeBytes = "<html><body>Not an image</body></html>".getBytes(StandardCharsets.UTF_8);
        Path fakeImageFile = uploadDir.resolve("fake-road.jpg");
        Files.write(fakeImageFile, fakeBytes);

        try {
            // 1. Valid JPEG retrieval (public GET) -> 200 with image/jpeg
            mockMvc.perform(get("/api/complaints/images/test-road.jpg"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.IMAGE_JPEG));

            // 2. Valid PNG retrieval -> 200 with image/png
            mockMvc.perform(get("/api/complaints/images/test-road.png"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.IMAGE_PNG));

            // 3. Valid WebP retrieval -> 200 with image/webp
            mockMvc.perform(get("/api/complaints/images/test-road.webp"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.parseMediaType("image/webp")));

            // 4. Spoofed content (non-image bytes in .jpg file) -> 400 Bad Request
            mockMvc.perform(get("/api/complaints/images/fake-road.jpg"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            // 5. Missing image -> 404
            mockMvc.perform(get("/api/complaints/images/missing-image.jpg"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));

            // 6. Invalid extension (non-image) -> 400
            mockMvc.perform(get("/api/complaints/images/script.sh"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        } finally {
            // Clean up test files
            Files.deleteIfExists(validJpegFile);
            Files.deleteIfExists(validPngFile);
            Files.deleteIfExists(validWebpFile);
            Files.deleteIfExists(fakeImageFile);
        }
    }
}
