package com.vspnest.staff;

import com.vspnest.common.dto.ApiResponse;
import com.vspnest.staff.dto.StaffDTOs.*;
import com.vspnest.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/staff")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STAFF')")
public class StaffController {

    private final StaffService staffService;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboard(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getDashboard(user)));
    }

    @GetMapping("/roster")
    public ResponseEntity<ApiResponse<List<RosterResponse>>> getRoster(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String week) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getRoster(user, date, week)));
    }

    @GetMapping("/tasks")
    public ResponseEntity<ApiResponse<List<TaskResponse>>> getTasks(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String propertyId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String date) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getTasks(user, propertyId, status, date)));
    }

    @PutMapping("/tasks/{id}")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTask(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @RequestBody TaskUpdateRequest request) {
        TaskResponse updated = staffService.updateTask(user, id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Task " + id + " updated successfully."));
    }

    @GetMapping("/tasks/summary")
    public ResponseEntity<ApiResponse<HousekeepingSummaryResponse>> getTaskSummary(
            @AuthenticationPrincipal User user,
            @RequestParam(value = "propertyId", required = false) String propertyId) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getTaskSummary(user, propertyId)));
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotifications(
            @AuthenticationPrincipal User user) {
        List<NotificationResponse> list = staffService.getNotifications(user);
        long unreadCount = list.stream().filter(n -> !n.isRead()).count();
        return ResponseEntity.ok(
                ApiResponse.<List<NotificationResponse>>builder()
                        .success(true)
                        .data(list)
                        .pagination(java.util.Map.of("unreadCount", (int) unreadCount))
                        .build());
    }

    @PutMapping("/notifications/read")
    public ResponseEntity<ApiResponse<Void>> markNotificationsRead(
            @AuthenticationPrincipal User user) {
        staffService.markNotificationsRead(user);
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked as read."));
    }

    @PutMapping("/properties/{id}/activate")
    public ResponseEntity<ApiResponse<Void>> activateProperty(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        staffService.activateProperty(user, id);
        return ResponseEntity.ok(ApiResponse.ok("Property " + id + " activated."));
    }

    @GetMapping("/properties")
    public ResponseEntity<ApiResponse<List<StaffPropertyResponse>>> getProperties(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getProperties(user)));
    }

    @GetMapping("/rooms/housekeeping")
    public ResponseEntity<ApiResponse<List<RoomStatusResponse>>> getHousekeepingRooms(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String propertyId) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getHousekeepingRooms(user, propertyId)));
    }

    @PutMapping("/rooms/{id}/housekeeping")
    public ResponseEntity<ApiResponse<RoomStatusResponse>> updateHousekeepingStatus(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @RequestBody RoomStatusUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.updateHousekeepingStatus(user, id, request)));
    }

    // ==================== Concierge ====================

    @GetMapping("/concierge")
    public ResponseEntity<ApiResponse<List<ConciergeStaffResponse>>> getAssignedConciergeRequests(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(
                ApiResponse.ok(staffService.listAssignedConciergeRequests(user, status)));
    }

    @PutMapping("/concierge/{id}/status")
    public ResponseEntity<ApiResponse<ConciergeStaffResponse>> updateConciergeStatus(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @RequestBody ConciergeStaffStatusRequest request) {
        return ResponseEntity.ok(
                ApiResponse.ok(staffService.updateConciergeStatus(user, id, request),
                        "Concierge request status updated."));
    }

    @PutMapping("/concierge/{id}/notes")
    public ResponseEntity<ApiResponse<ConciergeStaffResponse>> updateConciergeNotes(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @RequestBody ConciergeStaffNotesRequest request) {
        return ResponseEntity.ok(
                ApiResponse.ok(staffService.updateConciergeNotes(user, id, request),
                        "Concierge notes updated."));
    }
}