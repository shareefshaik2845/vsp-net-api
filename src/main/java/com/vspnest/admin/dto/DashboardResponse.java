package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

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
    private List<Map<String, Object>> salesChart;
    private List<Map<String, Object>> metricsInsights;
}
