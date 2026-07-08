package com.vspnest.superadmin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsResponse {
    private BigDecimal totalRevenue;
    private BigDecimal averageDailyRate;
    private Integer totalNights;
    private BigDecimal pendingBalance;
    private String currency;
    private PeriodInfo period;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PeriodInfo {
        private String from;
        private String to;
    }
}
