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
public class FavoriteResponse {
    private String id;
    private String propertyId;
    private String propertyName;
    private String propertyImage;
    private BigDecimal pricePerNight;
    private String location;
    private String createdAt;
}
