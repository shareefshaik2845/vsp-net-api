package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarEvent {
    private String id;
    private String propertyId;
    private String propertyName;
    private String guestName;
    private String checkIn;
    private String checkOut;
    private String status;
    private String type;
}
