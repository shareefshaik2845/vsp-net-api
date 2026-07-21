package com.vspnest.staff.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

public final class StaffDTOs {

    private StaffDTOs() {}

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DashboardResponse {
        private int pendingTasks;
        private int inProgressTasks;
        private int completedToday;
        private List<CheckoutItem> upcomingCheckouts;
        private int todaySchedule;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CheckoutItem {
        private String propertyId;
        private String propertyName;
        private String guestName;
        private String checkOutDate;
        private String checkOutTime;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class RosterResponse {
        private String id;
        private String shiftDate;
        private String startTime;
        private String endTime;
        private String roleDuty;
        private String notes;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TaskResponse {
        private String id;
        private String propertyId;
        private String propertyName;
        private String taskType;
        private String status;
        private String priority;
        private String scheduledDate;
        private String assignedTo;
        private String notes;
        private String completedAt;
        private String createdAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TaskUpdateRequest {
        private String status;
        private String notes;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class NotificationResponse {
        private String id;
        private String title;
        private String message;
        private String type;
        private boolean isRead;
        private String referenceType;
        private String referenceId;
        private String createdAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class HousekeepingSummaryResponse {
        private int totalToday;
        private int completed;
        private int pending;
        private int inProgress;
        private int overdue;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class StaffPropertyResponse {
        private String id;
        private String name;
        private String location;
        private String image;
        private boolean isActive;
        private boolean currentProperty;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class RoomStatusResponse {
        private String id;
        private String name;
        private String housekeepingStatus;
        private String assignedStaff;
        private String notes;
        private String lastUpdated;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class RoomStatusUpdateRequest {
        private String status;
        private String assignedStaff;
        private String notes;
    }

    // ==================== Concierge ====================

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ConciergeStaffResponse {
        private String id;
        private String userId;
        private String userName;
        private String requestType;
        private String description;
        private String status;
        private String preferredDateTime;
        private String staffNotes;
        private String createdAt;
        private String updatedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ConciergeStaffStatusRequest {
        private String status;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ConciergeStaffNotesRequest {
        private String notes;
    }
}
