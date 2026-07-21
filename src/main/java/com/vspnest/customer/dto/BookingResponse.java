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
    private Integer nightsCount;
    private BigDecimal baseAmount;
    private BigDecimal extraGuestAmount;
    private BigDecimal cleaningAmount;
    private BigDecimal discountAmount;
    private BigDecimal taxAmount;
    private BigDecimal totalAmount;
    private BigDecimal advancePaidAmount;
    private BigDecimal balanceAmount;
    private String status;
    private String specialRequests;
    private String couponCode;
    private String otaPlatform;
    private String cancellationReason;
    private BigDecimal refundAmount;
    private String createdAt;
    private String updatedAt;
    private String paymentStatus;
}
