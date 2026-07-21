package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConciergeAdminResponse {
    private String id;
    private String userId;
    private String userName;
    private String userEmail;
    private String userPhone;
    private String bookingId;
    private String bookingRef;
    private String requestType;
    private String description;
    private String status;
    private String preferredDateTime;
    private String assignedStaffId;
    private String assignedStaffName;
    private String staffNotes;
    private String createdAt;
    private String updatedAt;
}
