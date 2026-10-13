package com.fixmyway.controller;

import com.fixmyway.dto.request.UserRequest;
import com.fixmyway.dto.response.ApiResponse;
import com.fixmyway.dto.response.UserResponse;
import com.fixmyway.entity.Role;
import com.fixmyway.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Users", description = "User account management, profile updates, and administrative directory endpoints")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Validated
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    @Operation(
            summary = "Create user with role (Admin)",
            description = "Administrative endpoint to create a user account with explicit role (CITIZEN, WORKER, or ADMIN). Requires ADMIN role."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "User created successfully",
                    content = @Content(schema = @Schema(implementation = UserResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or duplicate email"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not an ADMIN")
    })
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> create(@Valid @RequestBody UserRequest req) {
        UserResponse response = userService.create(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "User created successfully"));
    }

    @Operation(
            summary = "List all users (Admin)",
            description = "Administrative endpoint to list all registered users, with optional filtering by role. Requires ADMIN role."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Users retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not an ADMIN")
    })
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAll(
            @Parameter(description = "Filter users by role (CITIZEN, WORKER, ADMIN)")
            @RequestParam(required = false) Role role) {
        List<UserResponse> responses = (role != null) ? userService.getByRole(role) : userService.getAll();
        return ResponseEntity.ok(ApiResponse.success(responses, "Users retrieved successfully"));
    }

    @Operation(
            summary = "Get user profile by ID",
            description = "Retrieves user profile information by ID. Restricted to the user themselves (self-access) or an ADMIN."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User retrieved successfully",
                    content = @Content(schema = @Schema(implementation = UserResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not authorized to view another user's profile"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getById(
            @Parameter(description = "Target user ID", required = true, example = "1")
            @PathVariable @Positive(message = "ID must be positive") Long id) {
        UserResponse response = userService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "User retrieved successfully"));
    }

    @Operation(
            summary = "Update user profile",
            description = "Updates user contact information or password. Restricted to the user themselves (self-access) or an ADMIN. Non-admin users cannot alter user roles."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User updated successfully",
                    content = @Content(schema = @Schema(implementation = UserResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller cannot update another user or modify roles without ADMIN role")
    })
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> update(
            @Parameter(description = "Target user ID", required = true, example = "1")
            @PathVariable @Positive(message = "ID must be positive") Long id,
            @Valid @RequestBody UserRequest req) {
        UserResponse response = userService.update(id, req);
        return ResponseEntity.ok(ApiResponse.success(response, "User updated successfully"));
    }

    @Operation(
            summary = "Delete user (Admin)",
            description = "Administrative endpoint to delete a user account by ID. Requires ADMIN role."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "User deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden: Caller is not an ADMIN"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @Parameter(description = "Target user ID", required = true, example = "1")
            @PathVariable @Positive(message = "ID must be positive") Long id) {
        userService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "User deleted successfully"));
    }
}

