package com.vspnest.superadmin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalResponse {
    private String id;
    private String resourceType;
    private String resourceId;
    private String action;
    private Map<String, Object> payload;
    private String requestedBy;
    private String requestedByName;
    private String approvedBy;
    private String approvedByName;
    private String status;
    private String createdAt;
    private String resolvedAt;
    private String rejectionReason;
}
