package com.vspnest.customer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConciergeRequestResponse {
    private String id;
    private String requestType;
    private String description;
    private String status;
    private String preferredDateTime;
    private String createdAt;
    private String updatedAt;
}
