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
public class PropertyUpdateRequest {
    private String name;
    private String tagline;
    private String description;
    private String location;
    private String state;
    private String city;
    private BigDecimal basePriceWeekday;
    private BigDecimal basePriceWeekend;
    private BigDecimal extraGuestCharge;
    private BigDecimal cleaningFee;
    private String amenities;
    private String rules;
    private String galleryUrlsToRemove;
}
