package com.fixmyway.service;

import com.fixmyway.dto.request.UserRequest;
import com.fixmyway.entity.Role;
import com.fixmyway.entity.User;
import com.fixmyway.exception.ResourceNotFoundException;
import com.fixmyway.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public User create(UserRequest req) {
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new IllegalArgumentException("A user with this email already exists");
        }
        User user = new User();
        user.setName(req.getName());
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        user.setRole(req.getRole() != null ? req.getRole() : Role.CITIZEN);
        return userRepository.save(user);
    }

    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id " + id));
    }

    public List<User> getAll() {
        return userRepository.findAll();
    }

    public List<User> getByRole(Role role) {
        return userRepository.findByRole(role);
    }

    public User update(Long id, UserRequest req) {
        User user = getById(id);
        user.setName(req.getName());
        user.setPhone(req.getPhone());
        if (req.getRole() != null) {
            user.setRole(req.getRole());
        }
        return userRepository.save(user);
    }

    public void delete(Long id) {
        User user = getById(id);
        userRepository.delete(user);
    }
}
