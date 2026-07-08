package com.vspnest.customer.dto;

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
    private String requestType;
    private String description;
    private String preferredDateTime;
}
