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
public class BookingSourceResponse {
    private String source;
    private String label;
    private Integer count;
    private BigDecimal revenue;
    private Double percentage;
}
