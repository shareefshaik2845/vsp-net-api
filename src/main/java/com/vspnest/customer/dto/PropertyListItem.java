package com.vspnest.customer.dto;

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
public class PropertyListItem {
    private String id;
    private String name;
    private String tagline;
    private String description;
    private String location;
    private String state;
    private String city;
    private String category;
    private BigDecimal basePriceWeekday;
    private BigDecimal basePriceWeekend;
    private BigDecimal extraGuestCharge;
    private BigDecimal cleaningFee;
    private String image;
    private List<String> gallery;
    private List<AmenityItem> amenities;
    private List<String> rules;
    private Double rating;
    private Integer reviewCount;
    private Boolean isAvailable;
    private Boolean isSaved;
}
