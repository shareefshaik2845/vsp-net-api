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
public class RefundResponse {
    private String id;
    private String bookingId;
    private String guestName;
    private BigDecimal amount;
    private String reason;
    private String status;
    private String processedBy;
    private String processedAt;
    private String createdAt;
}
