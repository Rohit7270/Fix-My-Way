package com.fixmyway.service;

import com.fixmyway.config.AppProperties;
import com.fixmyway.dto.request.ComplaintRequest;
import com.fixmyway.dto.response.ComplaintResponse;
import com.fixmyway.dto.response.PagedResponse;
import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import com.fixmyway.entity.Location;
import com.fixmyway.entity.User;
import com.fixmyway.exception.ResourceNotFoundException;
import com.fixmyway.mapper.ComplaintMapper;
import com.fixmyway.repository.ComplaintRepository;
import com.fixmyway.specification.ComplaintSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.fixmyway.entity.Role;
import com.fixmyway.security.SecurityUtils;
import org.springframework.security.access.AccessDeniedException;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final UserService userService;
    private final LocationService locationService;
    private final ComplaintMapper complaintMapper;
    private final AppProperties appProperties;
    private final SecurityUtils securityUtils;

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private static final Set<String> ALLOWED_SEVERITY_VALUES = Set.of(
            "LOW",
            "MEDIUM",
            "HIGH"
    );

    private User resolveReporter(Long requestedReporterId) {
        User currentUser = securityUtils.getCurrentUser()
                .orElseThrow(() -> new AccessDeniedException("Authentication required to file complaints"));

        if (securityUtils.isAdmin()) {
            if (requestedReporterId != null && !requestedReporterId.equals(currentUser.getId())) {
                log.info("Admin {} filing complaint on behalf of user ID {}", currentUser.getEmail(), requestedReporterId);
                return userService.findEntityById(requestedReporterId);
            }
            return currentUser;
        }
        if (requestedReporterId != null && !requestedReporterId.equals(currentUser.getId())) {
            log.warn("Citizen {} attempted to file complaint as user ID {}", currentUser.getEmail(), requestedReporterId);
            throw new AccessDeniedException("Citizens cannot file complaints on behalf of other users");
        }
        return currentUser;
    }

    /**
     * Registers a new complaint from structured JSON request.
     */
    @Transactional
    public ComplaintResponse register(ComplaintRequest request) {
        log.info("Registering complaint for reporterId: {}, locationId: {}", request.getReporterId(), request.getLocationId());
        User reporter = resolveReporter(request.getReporterId());
        Location location = locationService.findEntityById(request.getLocationId());

        Complaint complaint = complaintMapper.toEntity(request, reporter, location);
        Complaint saved = complaintRepository.save(complaint);
        log.info("Complaint registered successfully with ID: {}", saved.getId());
        return complaintMapper.toResponse(saved);
    }

    /**
     * Registers a new complaint with an optional road damage image file.
     */
    @Transactional
    public ComplaintResponse registerWithFile(Long reporterId, Long locationId, String description, String severity, MultipartFile image) {
        log.info("Registering complaint with image for reporterId: {}, locationId: {}", reporterId, locationId);
        User reporter = resolveReporter(reporterId);
        Location location = locationService.findEntityById(locationId);

        String imagePath = (image != null && !image.isEmpty()) ? storeImage(image) : null;
        Complaint complaint = complaintMapper.toEntity(description, severity, imagePath, reporter, location);

        Complaint saved = complaintRepository.save(complaint);
        log.info("Complaint registered with file with ID: {}", saved.getId());
        return complaintMapper.toResponse(saved);
    }

    private String storeImage(MultipartFile image) {
        String contentType = image.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("Only JPEG, PNG, and WebP images are allowed");
        }

        // Validate image magic bytes to prevent spoofed content types
        try (InputStream is = image.getInputStream()) {
            readAndValidateHeader(is, "Uploaded file is too small or corrupt to be a valid image");
        } catch (IOException e) {
            log.error("Failed to read uploaded image bytes", e);
            throw new IllegalArgumentException("Failed to read image content: " + e.getMessage(), e);
        }

        try {
            Path uploadPath = Path.of(appProperties.getUploadDir()).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            String extension = extractSafeExtension(image.getOriginalFilename());
            String filename = UUID.randomUUID() + extension;
            Path target = uploadPath.resolve(filename).normalize();

            if (!target.startsWith(uploadPath)) {
                throw new SecurityException("Invalid file destination path");
            }

            image.transferTo(target);
            return "/api/complaints/images/" + filename;
        } catch (IOException e) {
            log.error("Failed to store complaint image", e);
            throw new RuntimeException("Failed to store complaint image: " + e.getMessage(), e);
        }
    }

    private String extractSafeExtension(String originalFilename) {
        if (originalFilename != null && originalFilename.contains(".")) {
            String ext = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
            if (Set.of(".jpg", ".jpeg", ".png", ".webp").contains(ext)) {
                return ext;
            }
        }
        return ".jpg";
    }

    @Transactional(readOnly = true)
    public Path getImageFilePath(String filename) {
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\") || filename.contains("\0")) {
            throw new IllegalArgumentException("Invalid image filename");
        }
        if (!filename.matches("^[a-zA-Z0-9_\\-]+\\.(jpg|jpeg|png|webp)$")) {
            throw new IllegalArgumentException("Unsupported image filename format");
        }
        Path uploadPath = Path.of(appProperties.getUploadDir()).toAbsolutePath().normalize();
        Path filePath = uploadPath.resolve(filename).normalize();
        if (!filePath.startsWith(uploadPath)) {
            throw new SecurityException("Path traversal attempt detected");
        }
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new ResourceNotFoundException("Image not found: " + filename);
        }
        try {
            Path realUploadPath = uploadPath.toRealPath();
            Path realFilePath = filePath.toRealPath();
            if (!realFilePath.startsWith(realUploadPath) || !Files.isRegularFile(realFilePath)) {
                throw new SecurityException("Path traversal or symlink escape detected");
            }
            return realFilePath;
        } catch (IOException e) {
            throw new ResourceNotFoundException("Image not found: " + filename);
        }
    }

    public MediaType validateAndGetImageMediaType(Path filePath) {
        try (InputStream is = Files.newInputStream(filePath)) {
            return readAndValidateHeader(is, "File is too small or corrupt to be a valid image");
        } catch (IOException e) {
            log.error("Failed to read image file for format verification: {}", filePath, e);
            throw new RuntimeException("Failed to read image file: " + e.getMessage(), e);
        }
    }

    private MediaType readAndValidateHeader(InputStream is, String errorIfTooSmall) throws IOException {
        byte[] header = is.readNBytes(12);
        if (header.length < 12) {
            throw new IllegalArgumentException(errorIfTooSmall);
        }
        return validateImageHeader(header);
    }

    public MediaType validateImageHeader(byte[] header) {
        if (header == null || header.length < 12) {
            throw new IllegalArgumentException("File content does not contain enough data for image format verification");
        }
        // JPEG: FF D8 FF
        if ((header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
            return MediaType.IMAGE_JPEG;
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((header[0] & 0xFF) == 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47
                && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A) {
            return MediaType.IMAGE_PNG;
        }
        // WebP: RIFF .... WEBP
        if (header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return MediaType.parseMediaType("image/webp");
        }
        throw new IllegalArgumentException("File content does not match supported image formats (only JPEG, PNG, and WebP are allowed)");
    }

    @Transactional(readOnly = true)
    public ComplaintResponse getById(Long id) {
        Complaint complaint = findEntityById(id);
        return complaintMapper.toResponse(complaint);
    }

    @Transactional(readOnly = true)
    public Complaint findEntityById(Long id) {
        return complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with id " + id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ComplaintResponse> getFiltered(
            ComplaintStatus status,
            String severity,
            Long locationId,
            Long assignedWorkerId,
            Long reporterId,
            Pageable pageable
    ) {
        if (severity != null && !severity.isBlank()) {
            if (!ALLOWED_SEVERITY_VALUES.contains(severity.trim().toUpperCase())) {
                throw new IllegalArgumentException("Invalid severity: '" + severity + "'. Allowed values are: LOW, MEDIUM, HIGH");
            }
        }
        if (locationId != null && locationId <= 0) {
            throw new IllegalArgumentException("locationId must be positive");
        }
        if (assignedWorkerId != null && assignedWorkerId <= 0) {
            throw new IllegalArgumentException("assignedWorkerId must be positive");
        }
        if (reporterId != null && reporterId <= 0) {
            throw new IllegalArgumentException("reporterId must be positive");
        }

        if (reporterId != null) {
            securityUtils.validateSelfOrAdmin(reporterId, "filter complaints by");
        }
        if (assignedWorkerId != null) {
            securityUtils.validateWorkerOrAdmin(assignedWorkerId, "filter complaints by worker");
        }

        Specification<Complaint> spec = ComplaintSpecification.withFilters(
                status, severity, locationId, assignedWorkerId, reporterId
        );
        Page<Complaint> page = complaintRepository.findAll(spec, pageable);
        return PagedResponse.from(page.map(complaintMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ComplaintResponse> getByUser(Long userId, Pageable pageable) {
        securityUtils.validateSelfOrAdmin(userId, "view complaints for");
        Page<Complaint> page = complaintRepository.findByReportedBy_Id(userId, pageable);
        boolean isAdmin = securityUtils.isAdmin();
        return PagedResponse.from(page.map(c -> complaintMapper.toAuthorizedResponse(c, true, isAdmin)));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ComplaintResponse> getByLocation(Long locationId, Pageable pageable) {
        Page<Complaint> page = complaintRepository.findByLocation_Id(locationId, pageable);
        return PagedResponse.from(page.map(complaintMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ComplaintResponse> getByWorker(Long workerId, Pageable pageable) {
        securityUtils.validateWorkerOrAdmin(workerId, "view worker complaints");
        Page<Complaint> page = complaintRepository.findByAssignedWorker_Id(workerId, pageable);
        boolean isAdmin = securityUtils.isAdmin();
        return PagedResponse.from(page.map(c -> complaintMapper.toAuthorizedResponse(c, isAdmin, true)));
    }

    public void validateStatusTransition(ComplaintStatus currentStatus, ComplaintStatus newStatus) {
        if (currentStatus == ComplaintStatus.RESOLVED || currentStatus == ComplaintStatus.REJECTED) {
            throw new IllegalStateException("Cannot transition from terminal status " + currentStatus);
        }
        if (currentStatus == newStatus) {
            return;
        }
        boolean isValid = switch (currentStatus) {
            case PENDING -> (newStatus == ComplaintStatus.VERIFIED || newStatus == ComplaintStatus.REJECTED || newStatus == ComplaintStatus.ASSIGNED);
            case VERIFIED -> (newStatus == ComplaintStatus.ASSIGNED || newStatus == ComplaintStatus.REJECTED || newStatus == ComplaintStatus.IN_PROGRESS);
            case ASSIGNED -> (newStatus == ComplaintStatus.IN_PROGRESS || newStatus == ComplaintStatus.REJECTED || newStatus == ComplaintStatus.ASSIGNED);
            case IN_PROGRESS -> (newStatus == ComplaintStatus.RESOLVED);
            default -> false;
        };
        if (!isValid) {
            throw new IllegalStateException("Invalid status transition from " + currentStatus + " to " + newStatus);
        }
    }

    @Transactional
    public ComplaintResponse updateStatus(Long id, ComplaintStatus status) {
        log.info("Updating status for complaint ID {} to {}", id, status);
        Complaint complaint = findEntityById(id);
        validateStatusTransition(complaint.getStatus(), status);
        complaint.setStatus(status);
        complaint.setUpdatedAt(LocalDateTime.now());
        Complaint updated = complaintRepository.save(complaint);
        return complaintMapper.toResponse(updated);
    }

    @Transactional
    public ComplaintResponse assignWorker(Long complaintId, Long workerId) {
        log.info("Assigning worker ID {} to complaint ID {}", workerId, complaintId);
        Complaint complaint = findEntityById(complaintId);
        if (complaint.getStatus() == ComplaintStatus.RESOLVED || complaint.getStatus() == ComplaintStatus.REJECTED) {
            throw new IllegalStateException("Cannot assign worker to a " + complaint.getStatus() + " complaint");
        }
        if (complaint.getStatus() == ComplaintStatus.IN_PROGRESS) {
            throw new IllegalStateException("Cannot reassign worker while maintenance is in progress");
        }
        User worker = userService.findEntityById(workerId);
        if (worker.getRole() != Role.WORKER) {
            throw new IllegalArgumentException("User ID " + workerId + " is not a WORKER");
        }
        complaint.setAssignedWorker(worker);
        complaint.setStatus(ComplaintStatus.ASSIGNED);
        complaint.setUpdatedAt(LocalDateTime.now());
        Complaint updated = complaintRepository.save(complaint);
        return complaintMapper.toResponse(updated);
    }

    @Transactional
    public void delete(Long id) {
        log.info("Deleting complaint ID {}", id);
        Complaint complaint = findEntityById(id);
        if (!securityUtils.isAdmin()) {
            User current = securityUtils.getRequiredCurrentUser();
            if (!complaint.getReportedBy().getId().equals(current.getId())) {
                throw new AccessDeniedException("You are not authorized to delete another user's complaint");
            }
            if (complaint.getStatus() != ComplaintStatus.PENDING) {
                throw new IllegalStateException("Only complaints in PENDING status can be deleted by reporter");
            }
        }
        complaintRepository.delete(complaint);
    }
}
