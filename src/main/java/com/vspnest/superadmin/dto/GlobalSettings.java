package com.vspnest.superadmin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalSettings {
    private Integer taxRate;
    private Integer depositRate;
    private Boolean multiPropertyEnabled;
    private String defaultCurrency;
    private String timezone;
    private CancellationPolicy cancellationPolicy;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CancellationPolicy {
        private Integer freeCancellationDays;
        private Integer penaltyPercentAfter;
        private Integer noShowPenaltyPercent;
    }
}
