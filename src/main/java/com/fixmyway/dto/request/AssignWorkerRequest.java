package com.fixmyway.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Schema(description = "Payload to assign a worker to a complaint")
@Data
public class AssignWorkerRequest {

    @Schema(description = "ID of the registered WORKER to assign", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Worker id is required")
    @Positive(message = "Worker id must be positive")
    private Long workerId;
}

