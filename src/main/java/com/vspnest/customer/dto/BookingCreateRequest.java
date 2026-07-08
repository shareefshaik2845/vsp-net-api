package com.vspnest.customer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingCreateRequest {
    private String propertyId;
    private String checkInDate;
    private String checkOutDate;
    private Integer guestsCount;
    private String specialRequests;
    private String couponCode;
}
