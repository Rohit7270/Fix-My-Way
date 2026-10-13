package com.fixmyway.service;

import com.fixmyway.config.AppProperties;
import com.fixmyway.dto.request.ComplaintRequest;
import com.fixmyway.dto.response.ComplaintResponse;
import com.fixmyway.dto.response.UserResponse;
import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import com.fixmyway.entity.Location;
import com.fixmyway.entity.Role;
import com.fixmyway.entity.User;
import com.fixmyway.exception.ResourceNotFoundException;
import com.fixmyway.mapper.ComplaintMapper;
import com.fixmyway.repository.ComplaintRepository;
import com.fixmyway.security.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ComplaintServiceTest {

    @Mock
    private ComplaintRepository complaintRepository;

    @Mock
    private UserService userService;

    @Mock
    private LocationService locationService;

    @Mock
    private ComplaintMapper complaintMapper;

    @Mock
    private AppProperties appProperties;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private ComplaintService complaintService;

    private User sampleUser;
    private Location sampleLocation;
    private Complaint sampleComplaint;
    private ComplaintResponse sampleResponse;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setName("John Doe");
        sampleUser.setEmail("john@example.com");
        sampleUser.setRole(Role.CITIZEN);

        sampleLocation = new Location();
        sampleLocation.setId(10L);
        sampleLocation.setCity("Metropolis");

        sampleComplaint = Complaint.builder()
                .id(100L)
                .description("Deep pothole")
                .reportedBy(sampleUser)
                .location(sampleLocation)
                .status(ComplaintStatus.PENDING)
                .severity("HIGH")
                .build();

        sampleResponse = ComplaintResponse.builder()
                .id(100L)
                .description("Deep pothole")
                .status(ComplaintStatus.PENDING)
                .severity("HIGH")
                .reportedBy(UserResponse.builder().id(1L).name("John Doe").build())
                .build();
    }

    @Test
    @DisplayName("Register complaint successfully")
    void testRegisterComplaintSuccess() {
        ComplaintRequest req = ComplaintRequest.builder()
                .reporterId(1L)
                .locationId(10L)
                .description("Deep pothole")
                .severity("HIGH")
                .build();

        when(securityUtils.getCurrentUser()).thenReturn(Optional.of(sampleUser));
        when(locationService.findEntityById(10L)).thenReturn(sampleLocation);
        when(complaintMapper.toEntity(req, sampleUser, sampleLocation)).thenReturn(sampleComplaint);
        when(complaintRepository.save(any(Complaint.class))).thenReturn(sampleComplaint);
        when(complaintMapper.toResponse(sampleComplaint)).thenReturn(sampleResponse);

        ComplaintResponse response = complaintService.register(req);

        assertNotNull(response);
        assertEquals(100L, response.getId());
        assertEquals("Deep pothole", response.getDescription());
        verify(complaintRepository, times(1)).save(any(Complaint.class));
    }

    @Test
    @DisplayName("Get complaint by ID - throws ResourceNotFoundException when missing")
    void testGetByIdNotFound() {
        when(complaintRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> complaintService.getById(999L));
        verify(complaintRepository, times(1)).findById(999L);
    }

    @Test
    @DisplayName("Register complaint throws AccessDeniedException when unauthenticated even with supplied reporterId")
    void testRegisterComplaintUnauthenticatedThrows() {
        ComplaintRequest req = ComplaintRequest.builder()
                .reporterId(1L)
                .locationId(10L)
                .description("Deep pothole")
                .severity("HIGH")
                .build();

        when(securityUtils.getCurrentUser()).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> complaintService.register(req));
        verify(complaintRepository, never()).save(any(Complaint.class));
    }
}
