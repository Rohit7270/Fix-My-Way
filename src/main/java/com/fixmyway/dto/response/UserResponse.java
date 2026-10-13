package com.fixmyway.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fixmyway.entity.Role;
import com.fixmyway.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

@Schema(description = "Full user profile including contact information (available on authorized self and administrative views)")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponse extends UserSummaryResponse {

    @Schema(description = "User email address", example = "jane.doe@example.com")
    private String email;

    @Schema(description = "User phone number", example = "555-123-4567")
    private String phone;

    @Schema(description = "Assigned user role (CITIZEN, WORKER, ADMIN)", example = "CITIZEN")
    private Role role;

    @Schema(description = "Account creation timestamp", example = "2026-10-12T10:30:00")
    private LocalDateTime createdAt;

    public static UserResponse fromEntity(User user) {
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
}
