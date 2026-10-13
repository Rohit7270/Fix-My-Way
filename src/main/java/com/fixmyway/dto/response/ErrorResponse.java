package com.fixmyway.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Schema(description = "Standard error response representation")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErrorResponse {

    @Schema(description = "Success indicator, always false for errors", example = "false")
    @Builder.Default
    private boolean success = false;

    @Schema(description = "Error timestamp", example = "2026-10-12T10:05:00")
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    @Schema(description = "HTTP status code", example = "400")
    private int status;

    @Schema(description = "Safe error explanation message", example = "Validation failed for request parameters")
    private String message;

    @Schema(description = "Request URI path", example = "/api/complaints")
    private String path;

    public ErrorResponse(int status, String message, String path) {
        this.success = false;
        this.status = status;
        this.message = message;
        this.path = path;
        this.timestamp = LocalDateTime.now();
    }
}
