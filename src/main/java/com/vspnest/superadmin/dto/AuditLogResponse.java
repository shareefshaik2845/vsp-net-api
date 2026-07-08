package com.vspnest.superadmin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {
    private String id;
    private String userId;
    private String userName;
    private String userRole;
    private String action;
    private String targetType;
    private String targetId;
    private String details;
    private String timestamp;
}
