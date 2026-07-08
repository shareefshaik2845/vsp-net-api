package com.vspnest.admin.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarBlockResponse {
    private String id;
    private String propertyId;
    private String propertyName;
    private String startDate;
    private String endDate;
    private String reason;
    private String blockType;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    private String createdAt;
}
