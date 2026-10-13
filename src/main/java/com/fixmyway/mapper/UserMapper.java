package com.fixmyway.mapper;

import com.fixmyway.dto.request.RegisterRequest;
import com.fixmyway.dto.request.UserRequest;
import com.fixmyway.dto.response.UserResponse;
import com.fixmyway.dto.response.UserSummaryResponse;
import com.fixmyway.entity.Role;
import com.fixmyway.entity.User;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class UserMapper {

    public User toEntity(UserRequest request) {
        if (request == null) return null;
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setRole(request.getRole() != null ? request.getRole() : Role.CITIZEN);
        return user;
    }

    public User toEntity(RegisterRequest request) {
        if (request == null) return null;
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setRole(Role.CITIZEN);
        return user;
    }

    public UserSummaryResponse toSummaryResponse(User user) {
        if (user == null) return null;
        return UserSummaryResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .build();
    }

    public UserResponse toResponse(User user) {
        if (user == null) return null;
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }

    public List<UserResponse> toResponseList(List<User> users) {
        if (users == null) return Collections.emptyList();
        return users.stream()
                .map(this::toResponse)
                .toList();
    }
}
