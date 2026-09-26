package com.fixmyway.controller;

import com.fixmyway.dto.request.UserRequest;
import com.fixmyway.dto.response.ApiResponse;
import com.fixmyway.dto.response.UserResponse;
import com.fixmyway.entity.Role;
import com.fixmyway.entity.User;
import com.fixmyway.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Validated
public class UserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> create(@Valid @RequestBody UserRequest req) {
        User created = userService.create(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(UserResponse.fromEntity(created), "User created successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAll(@RequestParam(required = false) Role role) {
        List<User> users = (role != null) ? userService.getByRole(role) : userService.getAll();
        List<UserResponse> responses = users.stream().map(UserResponse::fromEntity).toList();
        return ResponseEntity.ok(ApiResponse.success(responses, "Users retrieved successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getById(
            @PathVariable @Positive(message = "ID must be positive") Long id) {
        User user = userService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(UserResponse.fromEntity(user), "User retrieved successfully"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> update(
            @PathVariable @Positive(message = "ID must be positive") Long id,
            @Valid @RequestBody UserRequest req) {
        User updated = userService.update(id, req);
        return ResponseEntity.ok(ApiResponse.success(UserResponse.fromEntity(updated), "User updated successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable @Positive(message = "ID must be positive") Long id) {
        userService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "User deleted successfully"));
    }
}
