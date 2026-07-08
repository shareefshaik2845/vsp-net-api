package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomStatusResponse {
    private String id;
    private String name;
    private String status;
    private String assignedStaff;
    private String notes;
    private String lastUpdated;
}
