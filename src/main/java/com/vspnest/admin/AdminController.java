package com.vspnest.admin;

import com.vspnest.admin.dto.*;
import com.vspnest.common.dto.ApiResponse;
import com.vspnest.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboard()));
    }

    @GetMapping("/properties")
    public ResponseEntity<ApiResponse<List<PropertyListItem>>> getProperties() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getProperties()));
    }

    @PutMapping("/properties/{id}/activate")
    public ResponseEntity<ApiResponse<PropertyListItem>> activateProperty(@PathVariable String id) {
        PropertyListItem activated = adminService.activateProperty(id);
        return ResponseEntity.ok(ApiResponse.ok(activated, "Property " + id + " activated."));
    }

    @GetMapping("/bookings")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> getBookings() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getBookings()));
    }

    @PostMapping("/bookings")
    public ResponseEntity<ApiResponse<BookingResponse>> createBooking(
            @Valid @RequestBody BookingResponse request,
            @AuthenticationPrincipal User user) {
        BookingResponse created = adminService.createBooking(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Booking " + created.getId() + " created successfully"));
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<ApiResponse<BookingResponse>> getBooking(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getBooking(id)));
    }

    @PutMapping("/bookings/{id}/status")
    public ResponseEntity<ApiResponse<BookingResponse>> updateBookingStatus(
            @PathVariable String id,
            @Valid @RequestBody BookingUpdateStatusRequest request,
            @AuthenticationPrincipal User user) {
        BookingResponse updated = adminService.updateBookingStatus(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Booking " + id + " status updated to " + request.getStatus()));
    }

    @GetMapping("/calendar/blocks")
    public ResponseEntity<ApiResponse<List<CalendarBlockResponse>>> getCalendarBlocks(
            @RequestParam(value = "propertyId", required = false) String propertyId,
            @RequestParam(value = "month", required = false) Integer month,
            @RequestParam(value = "year", required = false) Integer year) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getCalendarBlocks(propertyId, month, year)));
    }

    @PostMapping("/calendar/blocks")
    public ResponseEntity<ApiResponse<CalendarBlockResponse>> createCalendarBlock(
            @Valid @RequestBody CalendarBlockCreateRequest request,
            @AuthenticationPrincipal User user) {
        CalendarBlockResponse created = adminService.createCalendarBlock(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Calendar date block placed successfully! Dynamic availability locked."));
    }

    @DeleteMapping("/calendar/blocks/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteCalendarBlock(@PathVariable String id) {
        Map<String, Object> data = adminService.deleteCalendarBlock(id);
        return ResponseEntity.ok(ApiResponse.ok(data, "Exclusion restored. Inventory unlocked for block " + id + "."));
    }

    @GetMapping("/pricing/rules")
    public ResponseEntity<ApiResponse<List<PricingRuleResponse>>> getPricingRules(
            @RequestParam(value = "propertyId", required = false) String propertyId) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getPricingRules(propertyId)));
    }

    @PostMapping("/pricing/rules")
    public ResponseEntity<ApiResponse<PricingRuleResponse>> createPricingRule(
            @Valid @RequestBody PricingRuleCreateRequest request) {
        PricingRuleResponse created = adminService.createPricingRule(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Seasonal pricing rule '" + created.getName() + "' created."));
    }

    @PutMapping("/pricing/rules/{id}")
    public ResponseEntity<ApiResponse<PricingRuleResponse>> updatePricingRule(
            @PathVariable String id,
            @Valid @RequestBody PricingRuleUpdateRequest request) {
        PricingRuleResponse updated = adminService.updatePricingRule(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Pricing rule " + id + " updated successfully"));
    }

    @DeleteMapping("/pricing/rules/{id}")
    public ResponseEntity<ApiResponse<Void>> deletePricingRule(@PathVariable String id) {
        adminService.deletePricingRule(id);
        return ResponseEntity.ok(ApiResponse.ok("Pricing rule " + id + " has been deleted."));
    }

    @GetMapping("/coupons")
    public ResponseEntity<ApiResponse<List<CouponResponse>>> getCoupons() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getCoupons()));
    }

    @PostMapping("/coupons")
    public ResponseEntity<ApiResponse<CouponResponse>> createCoupon(
            @Valid @RequestBody CouponCreateRequest request) {
        CouponResponse created = adminService.createCoupon(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Coupon " + created.getCode() + " added to registry successfully!"));
    }

    @GetMapping("/coupons/{id}")
    public ResponseEntity<ApiResponse<CouponResponse>> getCoupon(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getCoupon(id)));
    }

    @PutMapping("/coupons/{id}")
    public ResponseEntity<ApiResponse<CouponResponse>> updateCoupon(
            @PathVariable String id,
            @Valid @RequestBody CouponUpdateRequest request) {
        CouponResponse updated = adminService.updateCoupon(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Coupon " + id + " updated successfully"));
    }

    @DeleteMapping("/coupons/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCoupon(@PathVariable String id) {
        adminService.deleteCoupon(id);
        return ResponseEntity.ok(ApiResponse.ok("Coupon " + id + " has been deleted."));
    }

    @GetMapping("/ota/channels")
    public ResponseEntity<ApiResponse<List<OTAChannelResponse>>> getOTAChannels() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getOTAChannels()));
    }

    @PutMapping("/ota/channels/{id}/sync")
    public ResponseEntity<ApiResponse<OTAChannelResponse>> updateOTASync(@PathVariable String id) {
        OTAChannelResponse updated = adminService.updateOTASync(id);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Sync triggered for " + updated.getPlatform() + ". Feeds synchronized successfully."));
    }

    @GetMapping("/rooms")
    public ResponseEntity<ApiResponse<List<RoomStatusResponse>>> getRooms(
            @RequestParam(value = "propertyId", required = false) String propertyId) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getRooms(propertyId)));
    }

    @PutMapping("/rooms/{id}/status")
    public ResponseEntity<ApiResponse<RoomStatusResponse>> updateRoomStatus(
            @PathVariable String id,
            @Valid @RequestBody RoomStatusUpdateRequest request) {
        RoomStatusResponse updated = adminService.updateRoomStatus(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Room " + id + " status updated to " + request.getStatus()));
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotifications() {
        Map<String, Object> result = adminService.getNotifications();
        @SuppressWarnings("unchecked")
        List<NotificationResponse> notifs = (List<NotificationResponse>) result.get("notifications");
        int unreadCount = (int) result.get("unreadCount");

        return ResponseEntity.ok(
                ApiResponse.<List<NotificationResponse>>builder()
                        .success(true)
                        .data(notifs)
                        .pagination(Map.of("unreadCount", unreadCount))
                        .build());
    }

    @PostMapping("/notifications")
    public ResponseEntity<ApiResponse<NotificationResponse>> createNotification(
            @Valid @RequestBody NotificationCreateRequest request) {
        NotificationResponse created = adminService.createNotification(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Notification created successfully"));
    }

    @PutMapping("/notifications/read")
    public ResponseEntity<ApiResponse<Void>> markNotificationsRead(
            @RequestBody MarkReadRequest request) {
        if (request.getNotificationIds() == null || request.getNotificationIds().isEmpty()) {
            adminService.markAllAsRead();
        } else {
            adminService.markMultipleAsRead(request);
        }
        return ResponseEntity.ok(ApiResponse.ok("Notifications marked as read."));
    }

    @DeleteMapping("/notifications/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(@PathVariable String id) {
        adminService.deleteNotification(id);
        return ResponseEntity.ok(ApiResponse.ok("Notification " + id + " has been deleted."));
    }
}
