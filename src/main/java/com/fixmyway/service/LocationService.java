package com.fixmyway.service;

import com.fixmyway.dto.request.LocationRequest;
import com.fixmyway.dto.response.LocationResponse;
import com.fixmyway.entity.Location;
import com.fixmyway.exception.ResourceNotFoundException;
import com.fixmyway.mapper.LocationMapper;
import com.fixmyway.repository.LocationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class LocationService {

    private final LocationRepository locationRepository;
    private final LocationMapper locationMapper;

    @Transactional
    public LocationResponse create(LocationRequest req) {
        log.info("Creating location for city: {}, area: {}", req.getCity(), req.getArea());
        Location location = locationMapper.toEntity(req);
        Location saved = locationRepository.save(location);
        log.info("Location created with ID: {}", saved.getId());
        return locationMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public LocationResponse getById(Long id) {
        Location location = findEntityById(id);
        return locationMapper.toResponse(location);
    }

    @Transactional(readOnly = true)
    public Location findEntityById(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found with id " + id));
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> getAll() {
        return locationMapper.toResponseList(locationRepository.findAll());
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> getByCity(String city) {
        return locationMapper.toResponseList(locationRepository.findByCityIgnoreCase(city));
    }
}
