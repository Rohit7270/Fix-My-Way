package com.fixmyway.service;

import com.fixmyway.dto.request.LocationRequest;
import com.fixmyway.entity.Location;
import com.fixmyway.exception.ResourceNotFoundException;
import com.fixmyway.repository.LocationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LocationService {

    private final LocationRepository locationRepository;

    public Location create(LocationRequest req) {
        Location location = new Location();
        location.setLatitude(req.getLatitude());
        location.setLongitude(req.getLongitude());
        location.setAddress(req.getAddress());
        location.setCity(req.getCity());
        location.setArea(req.getArea());
        return locationRepository.save(location);
    }

    public Location getById(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found with id " + id));
    }

    public List<Location> getAll() {
        return locationRepository.findAll();
    }

    public List<Location> getByCity(String city) {
        return locationRepository.findByCityIgnoreCase(city);
    }
}
