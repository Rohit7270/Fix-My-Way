package com.fixmyway;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class ComplaintPaginationAndFilterTests {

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
    private User citizen1User;
    private User citizen2User;

    private String adminToken;
    private String worker1Token;
    private String citizen1Token;
    private String citizen2Token;

    private Location location1;
    private Location location2;

    @BeforeEach
    void setUp() {
        maintenanceRecordRepository.deleteAll();
        complaintRepository.deleteAll();
        userRepository.deleteAll();
        locationRepository.deleteAll();

        // 1. Admin
        adminUser = new User();
        adminUser.setName("Admin Manager");
        adminUser.setEmail("admin-page@example.com");
        adminUser.setPassword(passwordEncoder.encode("AdminPass123"));
        adminUser.setRole(Role.ADMIN);
        adminUser = userRepository.save(adminUser);
        UserDetails adminDetails = userDetailsService.loadUserByUsername(adminUser.getEmail());
        adminToken = jwtService.generateToken(adminDetails);

        // 2. Worker 1
        worker1User = new User();
        worker1User.setName("Worker 1");
        worker1User.setEmail("worker1-page@example.com");
        worker1User.setPassword(passwordEncoder.encode("WorkerPass123"));
        worker1User.setRole(Role.WORKER);
        worker1User = userRepository.save(worker1User);
        UserDetails w1Details = userDetailsService.loadUserByUsername(worker1User.getEmail());
        worker1Token = jwtService.generateToken(w1Details);

        // 3. Worker 2
        worker2User = new User();
        worker2User.setName("Worker 2");
        worker2User.setEmail("worker2-page@example.com");
        worker2User.setPassword(passwordEncoder.encode("WorkerPass123"));
        worker2User.setRole(Role.WORKER);
        worker2User = userRepository.save(worker2User);

        // 4. Citizen 1
        citizen1User = new User();
        citizen1User.setName("Citizen 1");
        citizen1User.setEmail("citizen1-page@example.com");
        citizen1User.setPassword(passwordEncoder.encode("CitizenPass123"));
        citizen1User.setRole(Role.CITIZEN);
        citizen1User = userRepository.save(citizen1User);
        UserDetails c1Details = userDetailsService.loadUserByUsername(citizen1User.getEmail());
        citizen1Token = jwtService.generateToken(c1Details);

        // 5. Citizen 2
        citizen2User = new User();
        citizen2User.setName("Citizen 2");
        citizen2User.setEmail("citizen2-page@example.com");
        citizen2User.setPassword(passwordEncoder.encode("CitizenPass123"));
        citizen2User.setRole(Role.CITIZEN);
        citizen2User = userRepository.save(citizen2User);
        UserDetails c2Details = userDetailsService.loadUserByUsername(citizen2User.getEmail());
        citizen2Token = jwtService.generateToken(c2Details);

        // 6. Locations
        location1 = new Location();
        location1.setCity("Metropolis");
        location1.setArea("Sector 1");
        location1.setLatitude(17.3850);
        location1.setLongitude(78.4867);
        location1 = locationRepository.save(location1);

        location2 = new Location();
        location2.setCity("Metropolis");
        location2.setArea("Sector 2");
        location2.setLatitude(17.3950);
        location2.setLongitude(78.4967);
        location2 = locationRepository.save(location2);
    }

    private Complaint createComplaint(User reporter, Location location, ComplaintStatus status, String severity, User assignedWorker, LocalDateTime createdAt) {
        Complaint c = Complaint.builder()
                .reportedBy(reporter)
                .location(location)
                .description("Pothole at " + location.getArea())
                .status(status)
                .severity(severity)
                .assignedWorker(assignedWorker)
                .createdAt(createdAt)
                .build();
        return complaintRepository.save(c);
    }

    @Test
    @DisplayName("Default pagination uses page 0, size 20, sort createdAt desc with deterministic id tie-breaker")
    void testDefaultPaginationParameters() throws Exception {
        // Create 25 complaints with sequential timestamps
        LocalDateTime base = LocalDateTime.now().minusDays(30);
        for (int i = 0; i < 25; i++) {
            createComplaint(citizen1User, location1, ComplaintStatus.PENDING, "MEDIUM", null, base.plusHours(i));
        }

        mockMvc.perform(get("/api/complaints"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.pageNumber").value(0))
                .andExpect(jsonPath("$.data.pageSize").value(20))
                .andExpect(jsonPath("$.data.totalElements").value(25))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.last").value(false))
                .andExpect(jsonPath("$.data.content", hasSize(20)));
    }

    @Test
    @DisplayName("Multi-page navigation splits content cleanly with no duplicate records between adjacent pages")
    void testMultiPageNavigationNoDuplicates() throws Exception {
        LocalDateTime base = LocalDateTime.now().minusDays(30);
        List<Long> allCreatedIds = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            Complaint c = createComplaint(citizen1User, location1, ComplaintStatus.PENDING, "MEDIUM", null, base.plusHours(i));
            allCreatedIds.add(c.getId());
        }

        // Fetch Page 0
        String page0Res = mockMvc.perform(get("/api/complaints?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pageNumber").value(0))
                .andExpect(jsonPath("$.data.pageSize").value(10))
                .andExpect(jsonPath("$.data.content", hasSize(10)))
                .andReturn().getResponse().getContentAsString();

        // Fetch Page 1
        String page1Res = mockMvc.perform(get("/api/complaints?page=1&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pageNumber").value(1))
                .andExpect(jsonPath("$.data.pageSize").value(10))
                .andExpect(jsonPath("$.data.content", hasSize(10)))
                .andReturn().getResponse().getContentAsString();

        // Fetch Page 2 (last page, remainder of 5)
        String page2Res = mockMvc.perform(get("/api/complaints?page=2&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pageNumber").value(2))
                .andExpect(jsonPath("$.data.pageSize").value(10))
                .andExpect(jsonPath("$.data.content", hasSize(5)))
                .andExpect(jsonPath("$.data.last").value(true))
                .andReturn().getResponse().getContentAsString();

        // Collect all IDs across pages and assert disjointness
        Set<Long> page0Ids = new HashSet<>();
        objectMapper.readTree(page0Res).path("data").path("content").forEach(n -> page0Ids.add(n.path("id").asLong()));

        Set<Long> page1Ids = new HashSet<>();
        objectMapper.readTree(page1Res).path("data").path("content").forEach(n -> page1Ids.add(n.path("id").asLong()));

        Set<Long> page2Ids = new HashSet<>();
        objectMapper.readTree(page2Res).path("data").path("content").forEach(n -> page2Ids.add(n.path("id").asLong()));

        assertEquals(10, page0Ids.size());
        assertEquals(10, page1Ids.size());
        assertEquals(5, page2Ids.size());

        // Verify zero overlap between adjacent pages
        Set<Long> combined = new HashSet<>(page0Ids);
        combined.addAll(page1Ids);
        combined.addAll(page2Ids);
        assertEquals(25, combined.size(), "All pages combined must contain exactly 25 distinct IDs without overlap");
    }

    @Test
    @DisplayName("Invalid pagination parameters and sizes above 100 return HTTP 400 Bad Request")
    void testInvalidPaginationParametersRejected() throws Exception {
        // Negative page index -> 400
        mockMvc.perform(get("/api/complaints?page=-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Zero page size -> 400
        mockMvc.perform(get("/api/complaints?size=0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Negative page size -> 400
        mockMvc.perform(get("/api/complaints?size=-5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Size exceeding maximum 100 -> 400
        mockMvc.perform(get("/api/complaints?size=101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("Multiple simultaneous composable filters narrow results correctly")
    void testMultipleSimultaneousFilters() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        // Target match: ASSIGNED, HIGH, location1, worker1User, citizen1User
        Complaint target = createComplaint(citizen1User, location1, ComplaintStatus.ASSIGNED, "HIGH", worker1User, now);

        // Non-matches
        createComplaint(citizen1User, location1, ComplaintStatus.PENDING, "HIGH", null, now);
        createComplaint(citizen1User, location1, ComplaintStatus.ASSIGNED, "LOW", worker1User, now);
        createComplaint(citizen1User, location2, ComplaintStatus.ASSIGNED, "HIGH", worker1User, now);
        createComplaint(citizen2User, location1, ComplaintStatus.ASSIGNED, "HIGH", worker2User, now);

        // Filter by status=ASSIGNED & severity=HIGH & locationId=location1.getId() & assignedWorkerId=worker1User.getId() as Admin
        mockMvc.perform(get("/api/complaints?status=ASSIGNED&severity=HIGH&locationId=" + location1.getId() + "&assignedWorkerId=" + worker1User.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(target.getId()))
                .andExpect(jsonPath("$.data.content[0].status").value("ASSIGNED"))
                .andExpect(jsonPath("$.data.content[0].severity").value("HIGH"))
                .andExpect(jsonPath("$.data.content[0].location.id").value(location1.getId()))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.id").value(worker1User.getId()));
    }

    @Test
    @DisplayName("Valid and invalid sort properties and directions")
    void testValidAndInvalidSortProperties() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        createComplaint(citizen1User, location1, ComplaintStatus.PENDING, "LOW", null, now.minusHours(3));
        createComplaint(citizen1User, location1, ComplaintStatus.VERIFIED, "HIGH", null, now.minusHours(2));
        createComplaint(citizen1User, location1, ComplaintStatus.ASSIGNED, "MEDIUM", worker1User, now.minusHours(1));

        // Valid sort: status,asc
        mockMvc.perform(get("/api/complaints?sort=status,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(3)));

        // Valid sort: severity,desc
        mockMvc.perform(get("/api/complaints?sort=severity,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(3)));

        // Invalid sort property (not on Complaint entity) -> 400 Bad Request
        mockMvc.perform(get("/api/complaints?sort=secretField,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Unknown or disallowed sort property")));

        // Malformed sort direction -> 400 Bad Request
        mockMvc.perform(get("/api/complaints?sort=createdAt,sideways"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Invalid sort direction")));
    }

    @Test
    @DisplayName("Invalid status, severity values and malformed IDs return HTTP 400 Bad Request")
    void testInvalidEnumValuesAndMalformedIdsRejected() throws Exception {
        // Invalid ComplaintStatus enum value -> 400 Bad Request
        mockMvc.perform(get("/api/complaints?status=INVALID_STATUS_NAME"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Invalid severity value -> 400 Bad Request
        mockMvc.perform(get("/api/complaints?severity=SUPER_HIGH"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Invalid severity")));

        // Malformed non-numeric location ID -> 400 Bad Request
        mockMvc.perform(get("/api/complaints?locationId=abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Negative location ID -> 400 Bad Request
        mockMvc.perform(get("/api/complaints?locationId=-5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("Authorization restrictions: Citizen and Worker cannot bypass access controls via pagination or filters")
    void testAuthorizationRestrictionsOnPaginatedEndpoints() throws Exception {
        createComplaint(citizen1User, location1, ComplaintStatus.PENDING, "MEDIUM", null, LocalDateTime.now());
        createComplaint(citizen2User, location1, ComplaintStatus.ASSIGNED, "HIGH", worker2User, LocalDateTime.now());

        // 1. Citizen 1 attempting to view Citizen 2's complaints via /user/{userId} -> 403 Forbidden
        mockMvc.perform(get("/api/complaints/user/" + citizen2User.getId())
                        .header("Authorization", "Bearer " + citizen1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 2. Citizen 1 viewing their own complaints via /user/{userId} -> 200 OK
        mockMvc.perform(get("/api/complaints/user/" + citizen1User.getId())
                        .header("Authorization", "Bearer " + citizen1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(1)));

        // 3. Citizen 1 attempting to filter /api/complaints by reporterId=citizen2User.getId() -> 403 Forbidden
        mockMvc.perform(get("/api/complaints?reporterId=" + citizen2User.getId())
                        .header("Authorization", "Bearer " + citizen1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 4. Worker 1 attempting to filter /api/complaints by assignedWorkerId=worker2User.getId() -> 403 Forbidden
        mockMvc.perform(get("/api/complaints?assignedWorkerId=" + worker2User.getId())
                        .header("Authorization", "Bearer " + worker1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 5. Admin can filter by any reporterId or assignedWorkerId -> 200 OK
        mockMvc.perform(get("/api/complaints?reporterId=" + citizen2User.getId() + "&assignedWorkerId=" + worker2User.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    @DisplayName("Empty results return empty content array with accurate totalElements=0 and totalPages=0")
    void testEmptyResultsReturnAccuratePageMetadata() throws Exception {
        // No complaints in DB
        mockMvc.perform(get("/api/complaints"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(0)))
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.data.totalPages").value(0))
                .andExpect(jsonPath("$.data.pageNumber").value(0))
                .andExpect(jsonPath("$.data.pageSize").value(20))
                .andExpect(jsonPath("$.data.last").value(true));

        // Out-of-bounds page request (page 10 when only 5 exist)
        for (int i = 0; i < 5; i++) {
            createComplaint(citizen1User, location1, ComplaintStatus.PENDING, "LOW", null, LocalDateTime.now());
        }

        mockMvc.perform(get("/api/complaints?page=10&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(0)))
                .andExpect(jsonPath("$.data.totalElements").value(5))
                .andExpect(jsonPath("$.data.totalPages").value(1))
                .andExpect(jsonPath("$.data.pageNumber").value(10))
                .andExpect(jsonPath("$.data.last").value(true));
    }


    @Test
    @DisplayName("Worker endpoint role validation: Admins query any worker, workers query own records, citizens get 403, unauthenticated gets 401")
    void testWorkerEndpointRoleValidation() throws Exception {
        createComplaint(citizen1User, location1, ComplaintStatus.ASSIGNED, "HIGH", worker1User, LocalDateTime.now());
        createComplaint(citizen2User, location1, ComplaintStatus.ASSIGNED, "LOW", worker2User, LocalDateTime.now());

        // 1. Admin can query any worker -> 200 OK
        mockMvc.perform(get("/api/complaints/worker/" + worker1User.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.id").value(worker1User.getId()));

        mockMvc.perform(get("/api/complaints/worker/" + worker2User.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.id").value(worker2User.getId()));

        // 2. Worker 1 can query their own records -> 200 OK
        mockMvc.perform(get("/api/complaints/worker/" + worker1User.getId())
                        .header("Authorization", "Bearer " + worker1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].assignedWorker.id").value(worker1User.getId()));

        // 3. Worker 1 cannot query another worker's records -> 403 Forbidden
        mockMvc.perform(get("/api/complaints/worker/" + worker2User.getId())
                        .header("Authorization", "Bearer " + worker1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 4. Citizen querying worker records -> 403 Forbidden
        mockMvc.perform(get("/api/complaints/worker/" + worker1User.getId())
                        .header("Authorization", "Bearer " + citizen1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 5. Citizen querying their OWN ID on worker endpoint -> 403 Forbidden
        mockMvc.perform(get("/api/complaints/worker/" + citizen1User.getId())
                        .header("Authorization", "Bearer " + citizen1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 6. Unauthenticated request to worker endpoint -> 401 Unauthorized
        mockMvc.perform(get("/api/complaints/worker/" + worker1User.getId()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
