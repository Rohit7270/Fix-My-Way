package com.fixmyway.dto.request;

import com.fixmyway.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "Payload for creating or updating a user account")
@Data
public class UserRequest {

    @Schema(description = "Full name of the user", example = "John Worker", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    @Schema(description = "User email address", example = "john.worker@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    private String email;

    @Schema(description = "Contact phone number", example = "+1-555-987-6543")
    @Pattern(regexp = "^$|^[+0-9()\\-\\s]{7,15}$", message = "Phone number must be between 7 and 15 digits/standard symbols")
    @Size(max = 15, message = "Phone number cannot exceed 15 characters")
    private String phone;

    @Schema(description = "Password (minimum 6 characters; optional on update)", example = "WorkerPass123")
    @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
    private String password;

    @Schema(description = "User role (CITIZEN, WORKER, ADMIN). Only admins can assign or modify roles.", example = "WORKER")
    private Role role;
}

