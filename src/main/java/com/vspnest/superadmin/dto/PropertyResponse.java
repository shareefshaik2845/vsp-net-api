package com.vspnest.superadmin.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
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
public class PropertyResponse {
    private String id;
    private String name;
    private String tagline;
    private String description;
    private String location;
    private BigDecimal basePriceWeekday;
    private BigDecimal basePriceWeekend;
    private BigDecimal extraGuestCharge;
    private BigDecimal cleaningFee;
    private String state;
    private String city;
    private String image;
    private List<String> gallery;
    private List<AmenityItem> amenities;
    private List<String> rules;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    private String createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    private String updatedAt;
    private Boolean isActive;
}
