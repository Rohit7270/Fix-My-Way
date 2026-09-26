package com.fixmyway.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class AssignWorkerRequest {

    @NotNull(message = "Worker id is required")
    @Positive(message = "Worker id must be positive")
    private Long workerId;
}

