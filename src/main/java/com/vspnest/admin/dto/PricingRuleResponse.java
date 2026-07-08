package com.vspnest.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PricingRuleResponse {
    private String id;
    private String propertyId;
    private String propertyName;
    private String name;
    private String startDate;
    private String endDate;
    private BigDecimal weekdayPrice;
    private BigDecimal weekendPrice;
    private Double multiplier;
    private Boolean isActive;
}
