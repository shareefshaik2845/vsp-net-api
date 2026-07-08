package com.vspnest.staff;

import com.vspnest.booking.Booking;
import com.vspnest.booking.BookingRepository;
import com.vspnest.common.exception.ResourceNotFoundException;
import com.vspnest.common.exception.ResourceNotFoundException;
import com.vspnest.housekeeping.HousekeepingTask;
import com.vspnest.housekeeping.HousekeepingTask.TaskStatus;
import com.vspnest.housekeeping.HousekeepingTaskRepository;
import com.vspnest.notification.Notification;
import com.vspnest.notification.NotificationRepository;
import com.vspnest.property.Property;
import com.vspnest.property.PropertyImage;
import com.vspnest.property.PropertyRepository;
import com.vspnest.roster.Roster;
import com.vspnest.roster.RosterRepository;
import com.vspnest.settings.AppSettings;
import com.vspnest.settings.AppSettingsRepository;
import com.vspnest.staff.dto.StaffDTOs.*;
import com.vspnest.user.User;
import com.vspnest.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class StaffService {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static final Integer APP_SETTINGS_ID = 1;

    private final HousekeepingTaskRepository housekeepingTaskRepository;
    private final RosterRepository rosterRepository;
    private final NotificationRepository notificationRepository;
    private final PropertyRepository propertyRepository;
    private final AppSettingsRepository appSettingsRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    // ==================== Dashboard ====================

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(User user) {
        LocalDate today = LocalDate.now();

        List<HousekeepingTask> allTasks = housekeepingTaskRepository.findAll();

        long pending = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.PENDING).count();
        long inProgress = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
        long completedToday = allTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.COMPLETED)
                .filter(t -> t.getCompletedAt() != null && t.getCompletedAt().toLocalDate().equals(today))
                .count();

        List<Booking> confirmed = bookingRepository.findByStatus(Booking.BookingStatus.CONFIRMED);
        List<Booking> checkedIn = bookingRepository.findByStatus(Booking.BookingStatus.CHECKED_IN);
        List<CheckoutItem> checkouts = Stream.concat(confirmed.stream(), checkedIn.stream())
                .filter(b -> b.getCheckOutDate() != null && b.getCheckOutDate().equals(today))
                .map(this::toCheckoutItem)
                .collect(Collectors.toList());

        long todaySchedule = rosterRepository.findByShiftDate(today).size();

        return DashboardResponse.builder()
                .pendingTasks((int) pending)
                .inProgressTasks((int) inProgress)
                .completedToday((int) completedToday)
                .upcomingCheckouts(checkouts)
                .todaySchedule((int) todaySchedule)
                .build();
    }

    // ==================== Roster ====================

    /**
     * Roster visibility is kept team-wide (not scoped to the calling staff member),
     * matching the previous mock's behavior of returning every shift when only a
     * date/week filter was supplied. {@code week} is interpreted as the ISO
     * (yyyy-MM-dd) start-of-week date and expands to a 7-day range.
     */
    @Transactional(readOnly = true)
    public List<RosterResponse> getRoster(User user, String date, String week) {
        List<Roster> rosterList;
        if (date != null) {
            rosterList = rosterRepository.findByShiftDate(LocalDate.parse(date));
        } else if (week != null) {
            LocalDate weekStart = LocalDate.parse(week);
            rosterList = rosterRepository.findByShiftDateBetween(weekStart, weekStart.plusDays(6));
        } else {
            rosterList = rosterRepository.findAll(Sort.by(Sort.Direction.ASC, "shiftDate"));
        }

        return rosterList.stream()
                .map(this::toRosterResponse)
                .collect(Collectors.toList());
    }

    // ==================== Tasks ====================

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasks(String propertyId, String status, String date) {
        Long propId = propertyId != null ? Long.parseLong(propertyId) : null;
        LocalDate parsedDate = date != null ? LocalDate.parse(date) : null;

        return housekeepingTaskRepository.findAll().stream()
                .filter(t -> propId == null || (t.getProperty() != null && propId.equals(t.getProperty().getId())))
                .filter(t -> status == null || (t.getStatus() != null && t.getStatus().name().equalsIgnoreCase(status)))
                .filter(t -> parsedDate == null || parsedDate.equals(t.getScheduledDate()))
                .map(this::toTaskResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public TaskResponse updateTask(String id, TaskUpdateRequest request) {
        HousekeepingTask task = housekeepingTaskRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Task with ID " + id + " not found."));

        if (request.getStatus() != null) {
            TaskStatus newStatus = TaskStatus.valueOf(request.getStatus().toUpperCase());
            task.setStatus(newStatus);
            if (newStatus == TaskStatus.COMPLETED) {
                task.setCompletedAt(LocalDateTime.now());
            }
        }
        if (request.getNotes() != null) {
            task.setNotes(request.getNotes());
        }

        task = housekeepingTaskRepository.save(task);
        return toTaskResponse(task);
    }

    @Transactional(readOnly = true)
    public HousekeepingSummaryResponse getTaskSummary() {
        LocalDate today = LocalDate.now();

        List<HousekeepingTask> todayTasks = housekeepingTaskRepository.findByScheduledDate(today);

        int totalToday = todayTasks.size();
        int completed = (int) todayTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        int pending = (int) todayTasks.stream().filter(t -> t.getStatus() == TaskStatus.PENDING).count();
        int inProgress = (int) todayTasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();

        // Overdue = any non-completed task (regardless of day) whose scheduled date has passed.
        int overdue = (int) housekeepingTaskRepository.findAll().stream()
                .filter(t -> t.getStatus() != TaskStatus.COMPLETED)
                .filter(t -> t.getScheduledDate() != null && t.getScheduledDate().isBefore(today))
                .count();

        return HousekeepingSummaryResponse.builder()
                .totalToday(totalToday)
                .completed(completed)
                .pending(pending)
                .inProgress(inProgress)
                .overdue(overdue)
                .build();
    }

    // ==================== Notifications ====================

    /**
     * Notifications are scoped to the authenticated staff member, since the
     * {@code Notification} entity has a mandatory (nullable=false) FK to a single user.
     */
    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotifications(User user) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toNotificationResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void markNotificationsRead(User user) {
        List<Notification> unread = notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(user.getId());
        unread.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(unread);
    }

    // ==================== Properties ====================

    @Transactional(readOnly = true)
    public List<StaffPropertyResponse> getProperties() {
        List<Property> activeProperties = propertyRepository.findByIsActiveTrue();

        Long activePropertyId = appSettingsRepository.findById(APP_SETTINGS_ID)
                .map(AppSettings::getActiveProperty)
                .map(Property::getId)
                .orElse(null);

        return activeProperties.stream()
                .map(p -> toStaffPropertyResponse(p, activePropertyId))
                .collect(Collectors.toList());
    }

    // ==================== Activate Property ====================

    @Transactional
    public void activateProperty(String id) {
        Long propId = parseId(id);
        Property property = propertyRepository.findById(propId)
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + id + " not found."));
        AppSettings settings = appSettingsRepository.findById(1)
                .orElseThrow(() -> new ResourceNotFoundException("AppSettings not found."));
        settings.setActiveProperty(property);
        appSettingsRepository.save(settings);
    }

    // ==================== Housekeeping Rooms ====================

    @Transactional(readOnly = true)
    public List<RoomStatusResponse> getHousekeepingRooms(String propertyId) {
        List<HousekeepingTask> tasks;
        if (propertyId != null) {
            tasks = housekeepingTaskRepository.findByPropertyIdOrderByScheduledDateAsc(parseId(propertyId));
        } else {
            tasks = housekeepingTaskRepository.findAll();
        }
        return tasks.stream().map(this::toRoomStatus).collect(Collectors.toList());
    }

    @Transactional
    public RoomStatusResponse updateHousekeepingStatus(String roomId, RoomStatusUpdateRequest request) {
        HousekeepingTask task = housekeepingTaskRepository.findById(parseId(roomId))
                .orElseThrow(() -> new ResourceNotFoundException("Task with ID " + roomId + " not found."));

        if (request.getStatus() != null) {
            String status = request.getStatus().toUpperCase();
            if ("CLEAN".equals(status)) {
                task.setStatus(TaskStatus.COMPLETED);
                if (task.getCompletedAt() == null) task.setCompletedAt(java.time.LocalDateTime.now());
            } else if ("CLEANING".equals(status)) {
                task.setStatus(TaskStatus.IN_PROGRESS);
            } else if ("DIRTY".equals(status)) {
                task.setStatus(TaskStatus.PENDING);
            } else {
                task.setStatus(TaskStatus.valueOf(status));
            }
        }
        if (request.getAssignedStaff() != null) {
            task.setAssignedTo(userRepository.searchUsers(request.getAssignedStaff(), null).stream()
                    .findFirst().orElse(null));
        }
        if (request.getNotes() != null) {
            task.setNotes(request.getNotes());
        }

        task = housekeepingTaskRepository.save(task);
        return toRoomStatus(task);
    }

    private RoomStatusResponse toRoomStatus(HousekeepingTask task) {
        String hkStatus;
        switch (task.getStatus()) {
            case COMPLETED: case VERIFIED: hkStatus = "clean"; break;
            case IN_PROGRESS: hkStatus = "cleaning"; break;
            default: hkStatus = "dirty";
        }
        return RoomStatusResponse.builder()
                .id(String.valueOf(task.getId()))
                .name(task.getProperty() != null ? task.getProperty().getName() + " - " + task.getTaskType().name() : "Room")
                .housekeepingStatus(hkStatus)
                .assignedStaff(task.getAssignedTo() != null ? task.getAssignedTo().getName() : null)
                .notes(task.getNotes())
                .lastUpdated(task.getUpdatedAt() != null ? task.getUpdatedAt().format(ISO_FMT) : null)
                .build();
    }

    // ==================== Mapping helpers ====================

    private Long parseId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException e) {
            throw new ResourceNotFoundException("Task with ID " + id + " not found.");
        }
    }

    private TaskResponse toTaskResponse(HousekeepingTask task) {
        Property property = task.getProperty();
        return TaskResponse.builder()
                .id(String.valueOf(task.getId()))
                .propertyId(property != null ? String.valueOf(property.getId()) : null)
                .propertyName(property != null ? property.getName() : null)
                .taskType(task.getTaskType() != null ? task.getTaskType().name() : null)
                .status(task.getStatus() != null ? task.getStatus().name() : null)
                .priority(task.getPriority() != null ? task.getPriority().name() : null)
                .scheduledDate(task.getScheduledDate() != null ? task.getScheduledDate().format(DATE_FMT) : null)
                .assignedTo(task.getAssignedTo() != null ? task.getAssignedTo().getName() : null)
                .notes(task.getNotes())
                .completedAt(task.getCompletedAt() != null ? task.getCompletedAt().format(ISO_FMT) : null)
                .createdAt(task.getCreatedAt() != null ? task.getCreatedAt().format(ISO_FMT) : null)
                .build();
    }

    private RosterResponse toRosterResponse(Roster roster) {
        return RosterResponse.builder()
                .id(String.valueOf(roster.getId()))
                .shiftDate(roster.getShiftDate() != null ? roster.getShiftDate().format(DATE_FMT) : null)
                .startTime(roster.getStartTime() != null ? roster.getStartTime().format(TIME_FMT) : null)
                .endTime(roster.getEndTime() != null ? roster.getEndTime().format(TIME_FMT) : null)
                .roleDuty(roster.getRoleDuty())
                .notes(roster.getNotes())
                .build();
    }

    private NotificationResponse toNotificationResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(String.valueOf(notification.getId()))
                .title(notification.getTitle())
                .message(notification.getMessage())
                .type(notification.getType() != null ? notification.getType().name().toLowerCase() : "info")
                .isRead(Boolean.TRUE.equals(notification.getIsRead()))
                .referenceType(notification.getReferenceType())
                .referenceId(notification.getReferenceId() != null ? String.valueOf(notification.getReferenceId()) : null)
                .createdAt(notification.getCreatedAt() != null ? notification.getCreatedAt().format(ISO_FMT) : null)
                .build();
    }

    private StaffPropertyResponse toStaffPropertyResponse(Property property, Long activePropertyId) {
        String image = null;
        if (property.getImages() != null && !property.getImages().isEmpty()) {
            image = property.getImages().stream()
                    .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                    .map(PropertyImage::getImageUrl)
                    .findFirst()
                    .orElseGet(() -> property.getImages().get(0).getImageUrl());
        }

        return StaffPropertyResponse.builder()
                .id(String.valueOf(property.getId()))
                .name(property.getName())
                .location(property.getLocation())
                .image(image)
                .isActive(Boolean.TRUE.equals(property.getIsActive()))
                .currentProperty(activePropertyId != null && activePropertyId.equals(property.getId()))
                .build();
    }

    private CheckoutItem toCheckoutItem(Booking booking) {
        Property property = booking.getProperty();
        return CheckoutItem.builder()
                .propertyId(property != null ? String.valueOf(property.getId()) : null)
                .propertyName(property != null ? property.getName() : null)
                .guestName(booking.getUser() != null ? booking.getUser().getName() : null)
                .checkOutDate(booking.getCheckOutDate() != null ? booking.getCheckOutDate().format(DATE_FMT) : null)
                .checkOutTime(property != null ? property.getCheckOutTime() : null)
                .build();
    }
}
