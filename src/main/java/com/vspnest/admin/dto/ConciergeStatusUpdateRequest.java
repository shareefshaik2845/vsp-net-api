package com.vspnest.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConciergeStatusUpdateRequest {
    @NotBlank(message = "Status is required")
    @Pattern(regexp = "IN_PROGRESS|COMPLETED|CANCELLED",
             message = "Status must be one of: IN_PROGRESS, COMPLETED, CANCELLED")
    private String status;
}
