package com.vspnest.accountant.dto;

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
public class DashboardResponse {
    private BigDecimal totalRevenue;
    private BigDecimal pendingPayouts;
    private Integer completedTransactions;
    private Integer pendingRefunds;
    private BigDecimal revenueThisMonth;
    private BigDecimal revenueLastMonth;
    private List<MonthlyRevenueItem> monthlyRevenue;
    private List<TransactionItem> recentTransactions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonthlyRevenueItem {
        private Integer month;
        private Integer year;
        private BigDecimal revenue;
        private Integer bookingCount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransactionItem {
        private String id;
        private String bookingId;
        private String guestName;
        private String propertyName;
        private BigDecimal amount;
        private String paymentMethod;
        private String status;
        private String paidAt;
    }
}
