package com.fixmyway.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fixmyway.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(description = "Sanitized user summary containing public identifiers only (id and display name)")
@Data
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserSummaryResponse {

    @Schema(description = "User ID", example = "1")
    private Long id;

    @Schema(description = "User display name", example = "Jane Doe")
    private String name;

    public static UserSummaryResponse fromEntity(User user) {
        if (user == null) return null;
        return UserSummaryResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .build();
    }
}
