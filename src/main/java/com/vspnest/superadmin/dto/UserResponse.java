package com.vspnest.superadmin.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private String id;
    private String name;
    private String email;
    private String phone;
    private String role;
    private String roleLabel;
    private String status;
    private String avatar;
    private String createdAt;
    private String updatedAt;
    private String lastLoginAt;
    private String createdBy;
    private String updatedBy;
    private List<UserAuditEntry> auditLog;
}
