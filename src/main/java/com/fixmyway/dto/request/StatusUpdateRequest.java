package com.fixmyway.dto.request;

import com.fixmyway.entity.ComplaintStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "Payload for administrative complaint status update")
@Data
public class StatusUpdateRequest {

    @Schema(description = "New complaint status (VERIFIED or REJECTED)", example = "VERIFIED", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Status is required")
    private ComplaintStatus status;
}
