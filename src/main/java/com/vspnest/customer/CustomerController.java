package com.vspnest.customer;

import com.vspnest.common.dto.ApiResponse;
import com.vspnest.customer.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.vspnest.user.User;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/customer")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    // ==================== Properties ====================

    @GetMapping("/properties")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<PropertyListItem>>> listProperties(
            @AuthenticationPrincipal User user,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "category", required = false) String category) {
        return ResponseEntity.ok(
                ApiResponse.ok(customerService.listProperties(user, search, state, city, category)));
    }

    @GetMapping("/properties/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<ApiResponse<PropertyDetailResponse>> getProperty(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getPropertyDetail(id, user)));
    }

    // ==================== Pricing ====================

    @GetMapping("/pricing/tax-rate")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PricingTaxRateResponse>> getTaxRate(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getTaxRate(user)));
    }

    @GetMapping("/pricing/deposit-rate")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PricingDepositRateResponse>> getDepositRate(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getDepositRate(user)));
    }

    @GetMapping("/pricing/seasonal-rules")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getSeasonalRules(
            @AuthenticationPrincipal User user,
            @RequestParam(value = "propertyId", required = false) String propertyId) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getSeasonalRules(propertyId, user)));
    }

    // ==================== Stats ====================

    @GetMapping("/stats")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getStats(user)));
    }

    // ==================== Coupons ====================

    @GetMapping("/coupons")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<CouponSummary>>> listCoupons(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.listCoupons(user)));
    }

    @PostMapping("/coupons/validate")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<CouponValidateResponse>> validateCoupon(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CouponValidateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.validateCoupon(user, request)));
    }

    // ==================== Bookings ====================

    @PostMapping("/bookings")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<BookingResponse>> createBooking(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody BookingCreateRequest request) {
        BookingResponse booking = customerService.createBooking(user, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(booking, "Booking confirmed! Your reservation at " + booking.getPropertyName() + " is confirmed."));
    }

    @GetMapping("/bookings")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> listBookings(
            @AuthenticationPrincipal User user,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        Map<String, Object> result = customerService.listMyBookings(user, status, page, pageSize);
        @SuppressWarnings("unchecked")
        List<BookingResponse> bookings = (List<BookingResponse>) result.get("bookings");
        Map<String, Object> pagination = Map.of(
                "total", result.get("total"),
                "page", result.get("page"),
                "pageSize", result.get("pageSize"),
                "totalPages", result.get("totalPages"));
        return ResponseEntity.ok(
                ApiResponse.<List<BookingResponse>>builder()
                        .success(true)
                        .data(bookings)
                        .pagination(pagination)
                        .build());
    }

    @GetMapping("/bookings/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<BookingResponse>> getBooking(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getBooking(id, user)));
    }

    @PostMapping("/bookings/{id}/cancel")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> cancelBooking(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @Valid @RequestBody CancelBookingRequest request) {
        Map<String, Object> result = customerService.cancelBooking(id, request, user);
        String message = "Your booking " + id + " has been cancelled. Full refund of ₹" + result.get("refundAmount") + " will be processed within 5-7 business days.";
        return ResponseEntity.ok(ApiResponse.ok(result, message));
    }

    @GetMapping("/bookings/{id}/payment")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPayment(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getPaymentForBooking(id, user)));
    }

    @PostMapping("/bookings/{id}/payment")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> processPayment(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        String paymentMethod = body.getOrDefault("paymentMethod", "credit_card");
        Map<String, Object> result = customerService.processPayment(id, paymentMethod, user);
        String message = "Payment successful! ₹" + result.get("amount") + " paid.";
        return ResponseEntity.ok(ApiResponse.ok(result, message));
    }

    // ==================== Favorites ====================

    @GetMapping("/favorites")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<FavoriteResponse>>> listFavorites(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.listFavorites(user)));
    }

    @PostMapping("/favorites/{propertyId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> addFavorite(
            @AuthenticationPrincipal User user,
            @PathVariable String propertyId) {
        Map<String, Object> result = customerService.addFavorite(user, propertyId);
        String propertyName = customerService.getPropertyDetail(propertyId, user).getName();
        return ResponseEntity.ok(ApiResponse.ok(result, propertyName + " has been added to your saved resorts."));
    }

    @DeleteMapping("/favorites/{propertyId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Void>> removeFavorite(
            @AuthenticationPrincipal User user,
            @PathVariable String propertyId) {
        String propertyName = customerService.removeFavorite(user, propertyId);
        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message(propertyName + " removed from your saved resorts.")
                        .build());
    }

    // ==================== Profile ====================

    @GetMapping("/profile")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getProfile(user)));
    }

    @PutMapping("/profile")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UserProfileUpdateRequest request) {
        UserProfileResponse updated = customerService.updateProfile(user, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Profile updated successfully."));
    }

    @PutMapping("/profile/password")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PasswordChangeRequest request) {
        customerService.changePassword(user, request);
        return ResponseEntity.ok(ApiResponse.ok("Password changed successfully."));
    }

    // ==================== Notifications ====================

    @GetMapping("/notifications")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> listNotifications(
            @AuthenticationPrincipal User user) {
        Map<String, Object> result = customerService.listNotifications(user);
        @SuppressWarnings("unchecked")
        List<NotificationResponse> notifications = (List<NotificationResponse>) result.get("notifications");
        int unreadCount = (int) result.get("unreadCount");
        return ResponseEntity.ok(
                ApiResponse.<List<NotificationResponse>>builder()
                        .success(true)
                        .data(notifications)
                        .pagination(Map.of("unreadCount", unreadCount))
                        .build());
    }

    @PutMapping("/notifications/{id}/read")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Void>> markNotificationRead(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        customerService.markNotificationRead(id, user);
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read."));
    }

    @PutMapping("/notifications/read")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> markNotificationsRead(
            @AuthenticationPrincipal User user) {
        List<NotificationResponse> updated = customerService.markNotificationsRead(user);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Notifications marked as read."));
    }

    // ==================== Calendar ====================

    @GetMapping("/calendar")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<CalendarResponse>> getCalendar(
            @AuthenticationPrincipal User user,
            @RequestParam("propertyId") String propertyId,
            @RequestParam("month") int month,
            @RequestParam("year") int year) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getCalendar(propertyId, month, year, user)));
    }

    @GetMapping("/calendar/blocks")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getCalendarBlocks(
            @AuthenticationPrincipal User user,
            @RequestParam("propertyId") String propertyId,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getCalendarBlocks(propertyId, from, to, user)));
    }

    @GetMapping("/calendar/availability")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAvailability(
            @AuthenticationPrincipal User user,
            @RequestParam("propertyId") String propertyId,
            @RequestParam("from") String from,
            @RequestParam("to") String to) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getAvailability(propertyId, from, to, user)));
    }

    // ==================== Concierge ====================

    @GetMapping("/concierge")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<ConciergeRequestResponse>>> listConciergeRequests(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.listConciergeRequests(user)));
    }

    @PostMapping("/concierge")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<ConciergeRequestResponse>> createConciergeRequest(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ConciergeCreateRequest request) {
        ConciergeRequestResponse created = customerService.createConciergeRequest(user, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Your request has been submitted to the concierge team."));
    }

    // ==================== Invoices ====================

    @GetMapping("/invoices")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> listInvoices(
            @AuthenticationPrincipal User user,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.listInvoices(user, status, page, pageSize)));
    }

    @GetMapping("/invoices/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoice(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(customerService.getInvoice(id, user)));
    }
}
