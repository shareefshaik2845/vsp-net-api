package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarBlockCreateRequest {
    private String propertyId;
    private String startDate;
    private String endDate;
    private String reason;
    private String blockType;
}
