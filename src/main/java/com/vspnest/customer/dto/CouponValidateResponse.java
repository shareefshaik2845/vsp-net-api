package com.vspnest.customer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponValidateResponse {
    private String code;
    private String type;
    private BigDecimal value;
    private BigDecimal discountAmount;
    private String description;
    private Boolean isValid;
    private String error;
}
