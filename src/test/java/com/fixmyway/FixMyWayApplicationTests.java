package com.fixmyway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fixmyway.dto.request.*;
import com.fixmyway.entity.ComplaintStatus;
import com.fixmyway.entity.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class FixMyWayApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Context loads successfully")
    void contextLoads() {
    }

    @Test
    @DisplayName("End-to-end flow: User registration, Location registration, Complaint registration via JSON, assignment, and maintenance workflow")
    void testEndToEndComplaintLifecycle() throws Exception {
        // 1. Create a Citizen User
        UserRequest citizenReq = new UserRequest();
        citizenReq.setName("Rohit Thiruveedula");
        citizenReq.setEmail("rohit@example.com");
        citizenReq.setPhone("9876543210");
        citizenReq.setRole(Role.CITIZEN);

        String citizenJson = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(citizenReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Rohit Thiruveedula"))
                .andExpect(jsonPath("$.data.role").value("CITIZEN"))
                .andReturn().getResponse().getContentAsString();

        Long citizenId = objectMapper.readTree(citizenJson).path("data").path("id").asLong();

        // 2. Create a Maintenance Worker User
        UserRequest workerReq = new UserRequest();
        workerReq.setName("Suresh Kumar");
        workerReq.setEmail("suresh@example.com");
        workerReq.setPhone("9123456780");
        workerReq.setRole(Role.WORKER);

        String workerJson = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(workerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn().getResponse().getContentAsString();

        Long workerId = objectMapper.readTree(workerJson).path("data").path("id").asLong();

        // 3. Create a Location
        LocationRequest locReq = new LocationRequest();
        locReq.setLatitude(17.3850);
        locReq.setLongitude(78.4867);
        locReq.setAddress("MG Road, Near Metro Pillar 142");
        locReq.setCity("Hyderabad");
        locReq.setArea("Banjara Hills");

        String locJson = mockMvc.perform(post("/api/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(locReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.city").value("Hyderabad"))
                .andReturn().getResponse().getContentAsString();

        Long locationId = objectMapper.readTree(locJson).path("data").path("id").asLong();

        // 4. Register a Complaint via Structured JSON Request (matching resume specification)
        ComplaintRequest complaintReq = ComplaintRequest.builder()
                .reporterId(citizenId)
                .locationId(locationId)
                .description("Severe pothole damaging two-wheeler wheels")
                .imageUrl("https://example.com/images/pothole1.jpg")
                .severity("HIGH")
                .build();

        String complaintJson = mockMvc.perform(post("/api/complaints")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(complaintReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.description").value("Severe pothole damaging two-wheeler wheels"))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.severity").value("HIGH"))
                .andExpect(jsonPath("$.data.reportedBy.name").value("Rohit Thiruveedula"))
                .andExpect(jsonPath("$.data.location.city").value("Hyderabad"))
                .andReturn().getResponse().getContentAsString();

        Long complaintId = objectMapper.readTree(complaintJson).path("data").path("id").asLong();

        // 5. Update Status: Verify Complaint
        StatusUpdateRequest statusReq = new StatusUpdateRequest();
        statusReq.setStatus(ComplaintStatus.VERIFIED);

        mockMvc.perform(put("/api/complaints/" + complaintId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("VERIFIED"));

        // 6. Assign Complaint to Worker
        AssignWorkerRequest assignReq = new AssignWorkerRequest();
        assignReq.setWorkerId(workerId);

        mockMvc.perform(put("/api/complaints/" + complaintId + "/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assignReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.data.assignedWorker.name").value("Suresh Kumar"));

        // 7. Start Maintenance Repair Record
        MaintenanceRequest maintReq = new MaintenanceRequest();
        maintReq.setComplaintId(complaintId);
        maintReq.setWorkerId(workerId);
        maintReq.setNotes("Inspection done, dispatched asphalt mixture team");

        String maintJson = mockMvc.perform(post("/api/maintenance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(maintReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("STARTED"))
                .andReturn().getResponse().getContentAsString();

        Long maintenanceId = objectMapper.readTree(maintJson).path("data").path("id").asLong();

        // Verify complaint status transitioned to IN_PROGRESS
        mockMvc.perform(get("/api/complaints/" + complaintId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        // 8. Complete Maintenance Repair
        mockMvc.perform(put("/api/maintenance/" + maintenanceId + "/complete")
                        .param("notes", "Road patch repaired and leveled completely"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // Verify complaint status transitioned to RESOLVED
        mockMvc.perform(get("/api/complaints/" + complaintId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        // 9. Query user complaints
        mockMvc.perform(get("/api/complaints/user/" + citizenId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(1)));
    }

    @Test
    @DisplayName("Validation failure returns structured JSON error response")
    void testValidationFailure() throws Exception {
        UserRequest invalidUser = new UserRequest();
        invalidUser.setName(""); // Blank name
        invalidUser.setEmail("not-an-email"); // Invalid email

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidUser)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists());
    }
}
