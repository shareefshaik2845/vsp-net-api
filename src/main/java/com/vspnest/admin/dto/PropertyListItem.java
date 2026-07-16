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
public class PropertyListItem {
    private String id;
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
    private String image;
    private List<String> gallery;
    private List<Map<String, Object>> amenities;
    private List<String> rules;
    private Boolean isActive;
    private Boolean currentProperty;
}
