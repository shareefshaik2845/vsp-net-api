package com.vspnest.accountant.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingFinancialResponse {
    private String id;
    private String propertyId;
    private String propertyName;
    private String guestName;
    private String guestEmail;
    private String checkInDate;
    private String checkOutDate;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal netAmount;
    private String paymentStatus;
    private String refundStatus;
    private String createdAt;
}
