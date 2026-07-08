package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponse {
    private Integer totalBookings;
    private Integer activeBookings;
    private Integer pendingCheckIns;
    private Integer pendingCheckOuts;
    private Integer todayCheckouts;
    private BigDecimal revenueToday;
    private BigDecimal revenueThisMonth;
    private Double occupancyRate;
    private Double averageRating;
    private Integer reviewsCount;
    private List<CalendarEvent> upcomingEvents;
    private List<ActivityItem> recentActivity;
}
