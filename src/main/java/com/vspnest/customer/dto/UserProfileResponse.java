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
public class UserProfileResponse {
    private String id;
    private String name;
    private String email;
    private String phone;
    private String role;
    private String roleDisplayName;
    private String profileImageUrl;
    private String memberSince;
    private Integer totalBookings;
    private BigDecimal totalSpent;
}
