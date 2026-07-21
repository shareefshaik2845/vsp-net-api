package com.vspnest.customer.dto;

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
public class ConciergeCreateRequest {
    private String bookingId;

    @NotBlank(message = "Request type is required")
    @Pattern(regexp = "TRANSPORT|DINING|SPA|ACTIVITY|OTHER",
             message = "Invalid request type. Must be one of: TRANSPORT, DINING, SPA, ACTIVITY, OTHER")
    private String requestType;

    @NotBlank(message = "Description is required")
    private String description;

    private String preferredDateTime;
}
