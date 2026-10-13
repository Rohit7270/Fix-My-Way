package com.fixmyway.service;

import com.fixmyway.dto.request.UserRequest;
import com.fixmyway.dto.response.UserResponse;
import com.fixmyway.entity.Role;
import com.fixmyway.entity.User;
import com.fixmyway.exception.ResourceNotFoundException;
import com.fixmyway.mapper.UserMapper;
import com.fixmyway.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fixmyway.security.SecurityUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final SecurityUtils securityUtils;

    @Transactional
    public UserResponse create(UserRequest req) {
        log.info("Creating user with email: {}", req.getEmail());
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new IllegalArgumentException("A user with this email already exists");
        }
        if (req.getPassword() == null || req.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required for user creation");
        }
        if (req.getPassword().length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }
        User user = userMapper.toEntity(req);
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        User saved = userRepository.save(user);
        log.info("User created with ID: {}", saved.getId());
        return userMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        securityUtils.validateSelfOrAdmin(id, "view");
        User user = findEntityById(id);
        return userMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public User findEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id " + id));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAll() {
        return userMapper.toResponseList(userRepository.findAll());
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getByRole(Role role) {
        return userMapper.toResponseList(userRepository.findByRole(role));
    }

    @Transactional
    public UserResponse update(Long id, UserRequest req) {
        log.info("Updating user ID: {}", id);
        securityUtils.validateSelfOrAdmin(id, "update");
        User user = findEntityById(id);
        user.setName(req.getName());
        user.setPhone(req.getPhone());
        if (req.getRole() != null) {
            if (!securityUtils.isAdmin() && req.getRole() != user.getRole()) {
                throw new AccessDeniedException("Only administrators can modify user roles");
            }
            if (securityUtils.isAdmin()) {
                user.setRole(req.getRole());
            }
        }
        if (req.getPassword() != null && !req.getPassword().isBlank()) {
            if (req.getPassword().length() < 6) {
                throw new IllegalArgumentException("Password must be at least 6 characters");
            }
            user.setPassword(passwordEncoder.encode(req.getPassword()));
        }
        User updated = userRepository.save(user);
        return userMapper.toResponse(updated);
    }

    @Transactional
    public void delete(Long id) {
        log.info("Deleting user ID: {}", id);
        securityUtils.getCurrentUser().ifPresent(current -> {
            if (current.getId().equals(id)) {
                throw new IllegalArgumentException("Administrators cannot delete their own account");
            }
        });
        User user = findEntityById(id);
        userRepository.delete(user);
    }
}
