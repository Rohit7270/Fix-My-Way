package com.fixmyway.service;

import com.fixmyway.config.AppProperties;
import com.fixmyway.dto.request.ComplaintRequest;
import com.fixmyway.entity.Complaint;
import com.fixmyway.entity.ComplaintStatus;
import com.fixmyway.entity.Location;
import com.fixmyway.entity.User;
import com.fixmyway.exception.ResourceNotFoundException;
import com.fixmyway.repository.ComplaintRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final UserService userService;
    private final LocationService locationService;
    private final AppProperties appProperties;

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    /**
     * Registers a new complaint from structured JSON request.
     */
    @Transactional
    public Complaint register(ComplaintRequest request) {
        User reporter = userService.getById(request.getReporterId());
        Location location = locationService.getById(request.getLocationId());

        Complaint complaint = Complaint.builder()
                .description(request.getDescription())
                .imageUrl(request.getImageUrl())
                .reportedBy(reporter)
                .location(location)
                .severity(request.getSeverity() != null ? request.getSeverity().toUpperCase() : "MEDIUM")
                .status(ComplaintStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        return complaintRepository.save(complaint);
    }

    /**
     * Registers a new complaint with an optional road damage image file.
     */
    @Transactional
    public Complaint registerWithFile(Long reporterId, Long locationId, String description, String severity, MultipartFile image) {
        User reporter = userService.getById(reporterId);
        Location location = locationService.getById(locationId);

        Complaint complaint = Complaint.builder()
                .description(description)
                .reportedBy(reporter)
                .location(location)
                .severity(severity != null ? severity.toUpperCase() : "MEDIUM")
                .status(ComplaintStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        if (image != null && !image.isEmpty()) {
            File savedFile = storeImage(image);
            complaint.setImageUrl(savedFile.getPath());
        }

        return complaintRepository.save(complaint);
    }

    private File storeImage(MultipartFile image) {
        String contentType = image.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("Only JPEG, PNG, and WebP images are allowed");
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
            return target.toFile();
        } catch (IOException e) {
            log.error("Failed to store complaint image", e);
            throw new RuntimeException("Failed to store complaint image: " + e.getMessage(), e);
        }
    }

    private String extractSafeExtension(String originalFilename) {
        if (originalFilename != null && originalFilename.contains(".")) {
            String ext = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
            if (List.of(".jpg", ".jpeg", ".png", ".webp").contains(ext)) {
                return ext;
            }
        }
        return ".jpg";
    }

    @Transactional(readOnly = true)
    public Complaint getById(Long id) {
        return complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found with id " + id));
    }

    @Transactional(readOnly = true)
    public List<Complaint> getAll() {
        return complaintRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Complaint> getByUser(Long userId) {
        return complaintRepository.findByReportedBy_Id(userId);
    }

    @Transactional(readOnly = true)
    public List<Complaint> getByLocation(Long locationId) {
        return complaintRepository.findByLocation_Id(locationId);
    }

    @Transactional(readOnly = true)
    public List<Complaint> getByStatus(ComplaintStatus status) {
        return complaintRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<Complaint> getByWorker(Long workerId) {
        return complaintRepository.findByAssignedWorker_Id(workerId);
    }

    @Transactional
    public Complaint updateStatus(Long id, ComplaintStatus status) {
        Complaint complaint = getById(id);
        complaint.setStatus(status);
        complaint.setUpdatedAt(LocalDateTime.now());
        return complaintRepository.save(complaint);
    }

    @Transactional
    public Complaint assignWorker(Long complaintId, Long workerId) {
        Complaint complaint = getById(complaintId);
        User worker = userService.getById(workerId);
        complaint.setAssignedWorker(worker);
        complaint.setStatus(ComplaintStatus.ASSIGNED);
        complaint.setUpdatedAt(LocalDateTime.now());
        return complaintRepository.save(complaint);
    }

    @Transactional
    public void delete(Long id) {
        Complaint complaint = getById(id);
        complaintRepository.delete(complaint);
    }
}
