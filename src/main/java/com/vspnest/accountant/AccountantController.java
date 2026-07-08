package com.vspnest.accountant;

import com.vspnest.accountant.dto.*;
import com.vspnest.common.dto.ApiResponse;
import com.vspnest.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/accountant")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ACCOUNTANT')")
public class AccountantController {

    private final AccountantService accountantService;

    @GetMapping("/properties")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getProperties() {
        return ResponseEntity.ok(ApiResponse.ok(accountantService.getProperties()));
    }

    @PutMapping("/properties/{id}/activate")
    public ResponseEntity<ApiResponse<Void>> activateProperty(@PathVariable String id) {
        accountantService.activateProperty(id);
        return ResponseEntity.ok(ApiResponse.ok("Property " + id + " activated."));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(accountantService.getDashboard()));
    }

    @GetMapping("/dashboard/kpis")
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboardKpis(
            @RequestParam(value = "propertyId", required = false) String propertyId) {
        return ResponseEntity.ok(ApiResponse.ok(accountantService.getDashboard()));
    }

    @GetMapping("/bookings")
    public ResponseEntity<ApiResponse<List<BookingFinancialResponse>>> getBookings(
            @RequestParam(value = "paymentStatus", required = false) String paymentStatus,
            @RequestParam(value = "refundStatus", required = false) String refundStatus,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {

        Map<String, Object> result = accountantService.getBookings(paymentStatus, refundStatus, search, page, pageSize);
        @SuppressWarnings("unchecked")
        List<BookingFinancialResponse> bookings = (List<BookingFinancialResponse>) result.get("bookings");
        Object pagination = result.get("pagination");

        return ResponseEntity.ok(
                ApiResponse.<List<BookingFinancialResponse>>builder()
                        .success(true)
                        .data(bookings)
                        .pagination(pagination)
                        .build());
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<ApiResponse<BookingFinancialResponse>> getBooking(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(accountantService.getBooking(id)));
    }

    @GetMapping("/invoices")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> getInvoices(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {

        Map<String, Object> result = accountantService.getInvoices(status, search, page, pageSize);
        @SuppressWarnings("unchecked")
        List<InvoiceResponse> invoices = (List<InvoiceResponse>) result.get("invoices");
        Object pagination = result.get("pagination");
        Object summary = result.get("summary");

        return ResponseEntity.ok(
                ApiResponse.<List<InvoiceResponse>>builder()
                        .success(true)
                        .data(invoices)
                        .pagination(pagination)
                        .build());
    }

    @GetMapping("/invoices/{id}")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoice(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(accountantService.getInvoice(id)));
    }

    @PutMapping("/invoices/{id}")
    public ResponseEntity<ApiResponse<InvoiceResponse>> updateInvoice(
            @PathVariable String id,
            @Valid @RequestBody InvoiceUpdateRequest request) {
        InvoiceResponse updated = accountantService.updateInvoice(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Invoice " + id + " updated successfully"));
    }

    @GetMapping("/refunds")
    public ResponseEntity<ApiResponse<List<RefundResponse>>> getRefunds() {
        Map<String, Object> result = accountantService.getRefunds();
        @SuppressWarnings("unchecked")
        List<RefundResponse> refunds = (List<RefundResponse>) result.get("refunds");
        int totalPending = (int) result.get("totalPendingRefunds");
        Object totalObligation = result.get("totalRefundObligation");

        return ResponseEntity.ok(
                ApiResponse.<List<RefundResponse>>builder()
                        .success(true)
                        .data(refunds)
                        .pagination(Map.of("totalPending", totalPending, "totalRefundObligation", totalObligation))
                        .build());
    }

    @PutMapping("/refunds/{id}/process")
    public ResponseEntity<ApiResponse<Map<String, Object>>> processRefund(
            @PathVariable String id,
            @AuthenticationPrincipal User user) {
        Map<String, Object> result = accountantService.processRefund(id, user.getName());
        String message = (String) result.get("message");
        @SuppressWarnings("unchecked")
        Map<String, Object> processed = (Map<String, Object>) result.get("processed");
        return ResponseEntity.ok(ApiResponse.ok(processed, message));
    }

    @GetMapping("/export")
    public ResponseEntity<ApiResponse<ExportResponse>> exportReport(
            @RequestParam(value = "format", defaultValue = "csv") String format,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to) {
        return ResponseEntity.ok(ApiResponse.ok(accountantService.exportReport(format, from, to)));
    }

    @GetMapping("/reports/ledger/pdf")
    public ResponseEntity<ApiResponse<Map<String, Object>>> downloadLedgerPdf(
            @RequestParam(value = "propertyId", required = false) String propertyId,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to) {
        return ResponseEntity.ok(ApiResponse.ok(accountantService.generateLedgerReport("pdf", propertyId, from, to)));
    }

    @GetMapping("/reports/ledger/excel")
    public ResponseEntity<ApiResponse<Map<String, Object>>> downloadLedgerExcel(
            @RequestParam(value = "propertyId", required = false) String propertyId,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to) {
        return ResponseEntity.ok(ApiResponse.ok(accountantService.generateLedgerReport("xlsx", propertyId, from, to)));
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<NotificationItem>>> getNotifications(
            @AuthenticationPrincipal User user) {
        Map<String, Object> result = accountantService.getNotifications(user.getId());
        @SuppressWarnings("unchecked")
        List<NotificationItem> notifications = (List<NotificationItem>) result.get("notifications");
        int unreadCount = (int) result.get("unreadCount");

        return ResponseEntity.ok(
                ApiResponse.<List<NotificationItem>>builder()
                        .success(true)
                        .data(notifications)
                        .pagination(Map.of("unreadCount", unreadCount))
                        .build());
    }

    @PutMapping("/notifications/read")
    public ResponseEntity<ApiResponse<Void>> markAllNotificationsRead(
            @AuthenticationPrincipal User user) {
        accountantService.markAllNotificationsRead(user.getId());
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked as read"));
    }
}
