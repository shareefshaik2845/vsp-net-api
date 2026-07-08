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
public class PricingRuleCreateRequest {
    private String propertyId;
    private String name;
    private String startDate;
    private String endDate;
    private BigDecimal weekdayPrice;
    private BigDecimal weekendPrice;
    private Double multiplier;
    private Boolean isActive;
}
