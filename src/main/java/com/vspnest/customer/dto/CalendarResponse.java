package com.vspnest.customer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarResponse {
    private String propertyId;
    private Integer month;
    private Integer year;
    private List<String> availableDates;
    private List<String> blockedDates;
    private List<String> bookedDates;
    private Integer minStay;
    private Integer maxStay;
}
