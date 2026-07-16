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
public class BookingResponse {
    private String id;
    private String propertyId;
    private String propertyName;
    private String propertyImage;
    private String guestName;
    private String guestEmail;
    private String guestPhone;
    private String checkInDate;
    private String checkOutDate;
    private Integer guestsCount;
    private BigDecimal totalAmount;
    private String status;
    private String specialRequests;
    private BigDecimal discountAmount;
    private String couponCode;
    private String otaPlatform;
    private String createdAt;
    private String updatedAt;
    private String paymentStatus;
}
