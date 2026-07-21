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
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboard(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboard(user)));
    }

    @GetMapping("/properties")
    public ResponseEntity<ApiResponse<List<PropertyListItem>>> getProperties(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getProperties(user)));
    }

    @PutMapping("/properties/{id}/activate")
    public ResponseEntity<ApiResponse<PropertyListItem>> activateProperty(@PathVariable String id, @AuthenticationPrincipal User user) {
        PropertyListItem activated = adminService.activateProperty(id, user);
        return ResponseEntity.ok(ApiResponse.ok(activated, "Property " + id + " activated."));
    }

    @GetMapping("/bookings")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> getBookings(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getBookings(user)));
    }

    @PostMapping("/bookings")
    public ResponseEntity<ApiResponse<BookingResponse>> createBooking(
            @Valid @RequestBody BookingResponse request,
            @AuthenticationPrincipal User user) {
        BookingResponse created = adminService.createBooking(request, user);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Booking " + created.getId() + " created successfully"));
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<ApiResponse<BookingResponse>> getBooking(@PathVariable String id, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getBooking(id, user)));
    }

    @PutMapping("/bookings/{id}/status")
    public ResponseEntity<ApiResponse<BookingResponse>> updateBookingStatus(
            @PathVariable String id,
            @Valid @RequestBody BookingUpdateStatusRequest request,
            @AuthenticationPrincipal User user) {
        BookingResponse updated = adminService.updateBookingStatus(id, request, user);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Booking " + id + " status updated to " + request.getStatus()));
    }

    @GetMapping("/calendar/blocks")
    public ResponseEntity<ApiResponse<List<CalendarBlockResponse>>> getCalendarBlocks(
            @RequestParam(value = "propertyId", required = false) String propertyId,
            @RequestParam(value = "month", required = false) Integer month,
            @RequestParam(value = "year", required = false) Integer year,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getCalendarBlocks(propertyId, month, year, user)));
    }

    @PostMapping("/calendar/blocks")
    public ResponseEntity<ApiResponse<CalendarBlockResponse>> createCalendarBlock(
            @Valid @RequestBody CalendarBlockCreateRequest request,
            @AuthenticationPrincipal User user) {
        CalendarBlockResponse created = adminService.createCalendarBlock(request, user);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Calendar date block placed successfully! Dynamic availability locked."));
    }

    @DeleteMapping("/calendar/blocks/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteCalendarBlock(@PathVariable String id, @AuthenticationPrincipal User user) {
        Map<String, Object> data = adminService.deleteCalendarBlock(id, user);
        return ResponseEntity.ok(ApiResponse.ok(data, "Exclusion restored. Inventory unlocked for block " + id + "."));
    }

    @GetMapping("/pricing/rules")
    public ResponseEntity<ApiResponse<List<PricingRuleResponse>>> getPricingRules(
            @RequestParam(value = "propertyId", required = false) String propertyId,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getPricingRules(propertyId, user)));
    }

    @PostMapping("/pricing/rules")
    public ResponseEntity<ApiResponse<PricingRuleResponse>> createPricingRule(
            @Valid @RequestBody PricingRuleCreateRequest request,
            @AuthenticationPrincipal User user) {
        PricingRuleResponse created = adminService.createPricingRule(request, user);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Seasonal pricing rule '" + created.getName() + "' created."));
    }

    @PutMapping("/pricing/rules/{id}")
    public ResponseEntity<ApiResponse<PricingRuleResponse>> updatePricingRule(
            @PathVariable String id,
            @Valid @RequestBody PricingRuleUpdateRequest request,
            @AuthenticationPrincipal User user) {
        PricingRuleResponse updated = adminService.updatePricingRule(id, request, user);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Pricing rule " + id + " updated successfully"));
    }

    @DeleteMapping("/pricing/rules/{id}")
    public ResponseEntity<ApiResponse<Void>> deletePricingRule(@PathVariable String id, @AuthenticationPrincipal User user) {
        adminService.deletePricingRule(id, user);
        return ResponseEntity.ok(ApiResponse.ok("Pricing rule " + id + " has been deleted."));
    }

    @GetMapping("/coupons")
    public ResponseEntity<ApiResponse<List<CouponResponse>>> getCoupons(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getCoupons(user)));
    }

    @PostMapping("/coupons")
    public ResponseEntity<ApiResponse<CouponResponse>> createCoupon(
            @Valid @RequestBody CouponCreateRequest request,
            @AuthenticationPrincipal User user) {
        CouponResponse created = adminService.createCoupon(request, user);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Coupon " + created.getCode() + " added to registry successfully!"));
    }

    @GetMapping("/coupons/{id}")
    public ResponseEntity<ApiResponse<CouponResponse>> getCoupon(@PathVariable String id, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getCoupon(id, user)));
    }

    @PutMapping("/coupons/{id}")
    public ResponseEntity<ApiResponse<CouponResponse>> updateCoupon(
            @PathVariable String id,
            @Valid @RequestBody CouponUpdateRequest request,
            @AuthenticationPrincipal User user) {
        CouponResponse updated = adminService.updateCoupon(id, request, user);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Coupon " + id + " updated successfully"));
    }

    @DeleteMapping("/coupons/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCoupon(@PathVariable String id, @AuthenticationPrincipal User user) {
        adminService.deleteCoupon(id, user);
        return ResponseEntity.ok(ApiResponse.ok("Coupon " + id + " has been deleted."));
    }

    @GetMapping("/ota/channels")
    public ResponseEntity<ApiResponse<List<OTAChannelResponse>>> getOTAChannels(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getOTAChannels(user)));
    }

    @PutMapping("/ota/channels/{id}/sync")
    public ResponseEntity<ApiResponse<OTAChannelResponse>> updateOTASync(@PathVariable String id, @AuthenticationPrincipal User user) {
        OTAChannelResponse updated = adminService.updateOTASync(id, user);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Sync triggered for " + updated.getPlatform() + ". Feeds synchronized successfully."));
    }

    @GetMapping("/rooms")
    public ResponseEntity<ApiResponse<List<RoomStatusResponse>>> getRooms(
            @RequestParam(value = "propertyId", required = false) String propertyId,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getRooms(propertyId, user)));
    }

    @PutMapping("/rooms/{id}/status")
    public ResponseEntity<ApiResponse<RoomStatusResponse>> updateRoomStatus(
            @PathVariable String id,
            @Valid @RequestBody RoomStatusUpdateRequest request,
            @AuthenticationPrincipal User user) {
        RoomStatusResponse updated = adminService.updateRoomStatus(id, request, user);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Room " + id + " status updated to " + request.getStatus()));
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotifications(@AuthenticationPrincipal User user) {
        Map<String, Object> result = adminService.getNotifications(user);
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
            @Valid @RequestBody NotificationCreateRequest request,
            @AuthenticationPrincipal User user) {
        NotificationResponse created = adminService.createNotification(request, user);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Notification created successfully"));
    }

    @PutMapping("/notifications/read")
    public ResponseEntity<ApiResponse<Void>> markNotificationsRead(
            @RequestBody MarkReadRequest request,
            @AuthenticationPrincipal User user) {
        if (request.getNotificationIds() == null || request.getNotificationIds().isEmpty()) {
            adminService.markAllAsRead(user);
        } else {
            adminService.markMultipleAsRead(request, user);
        }
        return ResponseEntity.ok(ApiResponse.ok("Notifications marked as read."));
    }

    @DeleteMapping("/notifications/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(@PathVariable String id, @AuthenticationPrincipal User user) {
        adminService.deleteNotification(id, user);
        return ResponseEntity.ok(ApiResponse.ok("Notification " + id + " has been deleted."));
    }

    // ==================== Concierge Management ====================

    @GetMapping("/concierge")
    public ResponseEntity<ApiResponse<List<ConciergeAdminResponse>>> getConciergeRequests(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type) {
        return ResponseEntity.ok(
                ApiResponse.ok(adminService.listConciergeRequests(user, status, type)));
    }

    @PutMapping("/concierge/{id}/status")
    public ResponseEntity<ApiResponse<ConciergeAdminResponse>> updateConciergeStatus(
            @PathVariable String id,
            @Valid @RequestBody ConciergeStatusUpdateRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(
                ApiResponse.ok(adminService.updateConciergeStatus(user, id, request),
                        "Concierge request status updated."));
    }

    @PutMapping("/concierge/{id}/assign")
    public ResponseEntity<ApiResponse<ConciergeAdminResponse>> assignConciergeStaff(
            @PathVariable String id,
            @Valid @RequestBody ConciergeAssignRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(
                ApiResponse.ok(adminService.assignConciergeStaff(user, id, request),
                        "Staff assigned to concierge request."));
    }

    @PutMapping("/concierge/{id}/notes")
    public ResponseEntity<ApiResponse<ConciergeAdminResponse>> updateConciergeNotes(
            @PathVariable String id,
            @Valid @RequestBody ConciergeNotesRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(
                ApiResponse.ok(adminService.updateConciergeNotes(user, id, request),
                        "Concierge notes updated."));
    }

    @GetMapping("/staff")
    public ResponseEntity<ApiResponse<List<UserListItem>>> getStaffUsers(
            @AuthenticationPrincipal User user) {
        List<User> staff = adminService.listStaffUsers(user);
        List<UserListItem> items = staff.stream()
                .map(s -> new UserListItem(String.valueOf(s.getId()), s.getName(), s.getEmail()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok(items));
    }
}