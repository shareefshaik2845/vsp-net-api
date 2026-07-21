package com.vspnest.staff;

import com.vspnest.booking.Booking;
import com.vspnest.booking.BookingRepository;
import com.vspnest.common.exception.BadRequestException;
import com.vspnest.common.exception.ResourceNotFoundException;
import com.vspnest.concierge.ConciergeRequest;
import com.vspnest.concierge.ConciergeRequestRepository;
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
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
    private final ConciergeRequestRepository conciergeRequestRepository;

    // ==================== Tenant helpers ====================

    private Long getTenantId(User user) {
        return user.getTenantId();
    }

    // ==================== Dashboard ====================

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(User user) {
        LocalDate today = LocalDate.now();
        Long tenantId = getTenantId(user);

        List<HousekeepingTask> todayTasks = housekeepingTaskRepository.findByScheduledDateAndSuperAdminId(today, tenantId);

        long pending = housekeepingTaskRepository.findByStatusAndSuperAdminId(TaskStatus.PENDING, tenantId).size();
        long inProgress = housekeepingTaskRepository.findByStatusAndSuperAdminId(TaskStatus.IN_PROGRESS, tenantId).size();
        long completedToday = todayTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.COMPLETED)
                .filter(t -> t.getCompletedAt() != null && t.getCompletedAt().toLocalDate().equals(today))
                .count();

        List<Booking> confirmed = bookingRepository.findByStatusAndSuperAdminId(Booking.BookingStatus.CONFIRMED, tenantId);
        List<Booking> checkedIn = bookingRepository.findByStatusAndSuperAdminId(Booking.BookingStatus.CHECKED_IN, tenantId);

        List<CheckoutItem> checkouts = Stream.concat(confirmed.stream(), checkedIn.stream())
                .filter(b -> b.getCheckOutDate() != null && b.getCheckOutDate().equals(today))
                .map(this::toCheckoutItem)
                .collect(Collectors.toList());

        long todaySchedule = rosterRepository.findByShiftDate(today, tenantId).size();

        return DashboardResponse.builder()
                .pendingTasks((int) pending)
                .inProgressTasks((int) inProgress)
                .completedToday((int) completedToday)
                .upcomingCheckouts(checkouts)
                .todaySchedule((int) todaySchedule)
                .build();
    }

    // ==================== Roster ====================

    @Transactional(readOnly = true)
    public List<RosterResponse> getRoster(User user, String date, String week) {
        Long tenantId = getTenantId(user);
        List<Roster> rosterList;
        if (date != null) {
            rosterList = rosterRepository.findByShiftDate(LocalDate.parse(date), tenantId);
        } else if (week != null) {
            LocalDate weekStart = LocalDate.parse(week);
            rosterList = rosterRepository.findByShiftDateBetween(weekStart, weekStart.plusDays(6), tenantId);
        } else {
            rosterList = rosterRepository.findAll(Sort.by(Sort.Direction.ASC, "shiftDate")).stream()
                    .filter(r -> r.getUser() != null && tenantId.equals(r.getUser().getTenantId()))
                    .collect(Collectors.toList());
        }
        return rosterList.stream()
                .map(this::toRosterResponse)
                .collect(Collectors.toList());
    }

    // ==================== Tasks ====================

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasks(User user, String propertyId, String status, String date) {
        Long propId = propertyId != null ? Long.parseLong(propertyId) : null;
        LocalDate parsedDate = date != null ? LocalDate.parse(date) : null;
        TaskStatus parsedStatus = status != null ? TaskStatus.valueOf(status.toUpperCase()) : null;
        Long tenantId = getTenantId(user);

        Stream<HousekeepingTask> stream;
        if (propId != null) {
            stream = housekeepingTaskRepository.findByPropertyIdAndSuperAdminIdOrderByScheduledDateAsc(propId, tenantId).stream();
        } else if (parsedDate != null) {
            stream = housekeepingTaskRepository.findByScheduledDateAndSuperAdminId(parsedDate, tenantId).stream();
        } else if (parsedStatus != null) {
            stream = housekeepingTaskRepository.findByStatusAndSuperAdminId(parsedStatus, tenantId).stream();
        } else {
            stream = housekeepingTaskRepository.findBySuperAdminId(tenantId).stream()
                    .filter(t -> t.getProperty() != null);
        }

        return stream
                .filter(t -> propId == null || (t.getProperty() != null && propId.equals(t.getProperty().getId())))
                .filter(t -> parsedStatus == null || (t.getStatus() != null && t.getStatus() == parsedStatus))
                .filter(t -> parsedDate == null || parsedDate.equals(t.getScheduledDate()))
                .map(this::toTaskResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public TaskResponse updateTask(User user, String id, TaskUpdateRequest request) {
        Long tenantId = getTenantId(user);
        HousekeepingTask task = housekeepingTaskRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Task with ID " + id + " not found."));

        if (task.getProperty() == null || !tenantId.equals(task.getProperty().getSuperAdminId())) {
            throw new ResourceNotFoundException("Task with ID " + id + " not found.");
        }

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
    public HousekeepingSummaryResponse getTaskSummary(User user, String propertyId) {
        LocalDate today = LocalDate.now();
        Long tenantId = getTenantId(user);

        List<HousekeepingTask> todayTasks = housekeepingTaskRepository.findByScheduledDateAndSuperAdminId(today, tenantId);

        if (propertyId != null) {
            Long propId = Long.parseLong(propertyId);
            todayTasks = todayTasks.stream()
                    .filter(t -> t.getProperty() != null && t.getProperty().getId().equals(propId))
                    .collect(Collectors.toList());
        }

        int totalToday = todayTasks.size();
        int completed = (int) todayTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        int pending = (int) todayTasks.stream().filter(t -> t.getStatus() == TaskStatus.PENDING).count();
        int inProgress = (int) todayTasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();

        int overdue;
        if (propertyId != null) {
            Long propId = Long.parseLong(propertyId);
            overdue = (int) housekeepingTaskRepository.findByScheduledDateAndSuperAdminId(today, tenantId).stream()
                    .filter(t -> t.getStatus() != TaskStatus.COMPLETED
                            && t.getProperty() != null && t.getProperty().getId().equals(propId))
                    .count();
        } else {
            overdue = (int) housekeepingTaskRepository.countByStatusNotAndScheduledDateBeforeAndSuperAdminId(
                    TaskStatus.COMPLETED, today, tenantId);
        }

        return HousekeepingSummaryResponse.builder()
                .totalToday(totalToday)
                .completed(completed)
                .pending(pending)
                .inProgress(inProgress)
                .overdue(overdue)
                .build();
    }

    // ==================== Notifications ====================

    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotifications(User user) {
        Long tenantId = getTenantId(user);
        return notificationRepository.findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId).stream()
                .map(this::toNotificationResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void markNotificationsRead(User user) {
        Long tenantId = getTenantId(user);
        List<Notification> unread = notificationRepository.findByUserIdAndIsReadFalseAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId);
        unread.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(unread);
    }

    // ==================== Properties ====================

    @Transactional(readOnly = true)
    public List<StaffPropertyResponse> getProperties(User user) {
        Long tenantId = getTenantId(user);
        List<Property> activeProperties = propertyRepository.findByIsActiveTrueAndSuperAdminId(tenantId);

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
    public void activateProperty(User user, String id) {
        Long propId = parseId(id);
        Long tenantId = getTenantId(user);
        Property property = propertyRepository.findById(propId)
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + id + " not found."));

        if (!tenantId.equals(property.getSuperAdminId())) {
            throw new ResourceNotFoundException("Property with ID " + id + " not found.");
        }

        AppSettings settings = appSettingsRepository.findById(APP_SETTINGS_ID)
                .orElseThrow(() -> new ResourceNotFoundException("AppSettings not found."));
        settings.setActiveProperty(property);
        appSettingsRepository.save(settings);
    }

    // ==================== Housekeeping Rooms ====================

    @Transactional(readOnly = true)
    public List<RoomStatusResponse> getHousekeepingRooms(User user, String propertyId) {
        Long tenantId = getTenantId(user);
        List<HousekeepingTask> tasks;
        if (propertyId != null) {
            tasks = housekeepingTaskRepository.findByPropertyIdAndSuperAdminIdOrderByScheduledDateAsc(parseId(propertyId), tenantId);
        } else {
            tasks = housekeepingTaskRepository.findBySuperAdminId(tenantId);
        }
        return tasks.stream().map(this::toRoomStatus).collect(Collectors.toList());
    }

    @Transactional
    public RoomStatusResponse updateHousekeepingStatus(User user, String roomId, RoomStatusUpdateRequest request) {
        Long tenantId = getTenantId(user);
        HousekeepingTask task = housekeepingTaskRepository.findById(parseId(roomId))
                .orElseThrow(() -> new ResourceNotFoundException("Task with ID " + roomId + " not found."));

        if (task.getProperty() == null || !tenantId.equals(task.getProperty().getSuperAdminId())) {
            throw new ResourceNotFoundException("Task with ID " + roomId + " not found.");
        }

        if (request.getStatus() != null) {
            String status = request.getStatus().toUpperCase();
            if ("CLEAN".equals(status)) {
                task.setStatus(TaskStatus.COMPLETED);
                if (task.getCompletedAt() == null) task.setCompletedAt(LocalDateTime.now());
            } else if ("CLEANING".equals(status)) {
                task.setStatus(TaskStatus.IN_PROGRESS);
            } else if ("DIRTY".equals(status)) {
                task.setStatus(TaskStatus.PENDING);
            } else {
                task.setStatus(TaskStatus.valueOf(status));
            }
        }
        if (request.getAssignedStaff() != null) {
            task.setAssignedTo(userRepository.searchUsers(request.getAssignedStaff(), null, tenantId, Pageable.unpaged()).stream()
                    .findFirst().orElse(null));
        }
        if (request.getNotes() != null) {
            task.setNotes(request.getNotes());
        }

        task = housekeepingTaskRepository.save(task);
        return toRoomStatus(task);
    }

    // ==================== Mapping helpers ====================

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

    // ==================== Concierge ====================

    @Transactional(readOnly = true)
    public List<ConciergeStaffResponse> listAssignedConciergeRequests(User user, String status) {
        Long tenantId = getTenantId(user);
        List<ConciergeRequest> requests;

        if (status != null && !status.isBlank()) {
            ConciergeRequest.RequestStatus filterStatus;
            try {
                filterStatus = ConciergeRequest.RequestStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid status filter: " + status);
            }
            requests = conciergeRequestRepository
                    .findByAssignedStaffIdAndSuperAdminIdAndStatus(user.getId(), tenantId, filterStatus);
        } else {
            requests = conciergeRequestRepository.findByAssignedStaffIdAndSuperAdminId(user.getId(), tenantId);
        }

        return requests.stream()
                .map(this::toConciergeStaffResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ConciergeStaffResponse updateConciergeStatus(User user, String id, ConciergeStaffStatusRequest request) {
        Long tenantId = getTenantId(user);
        ConciergeRequest concierge = conciergeRequestRepository.findById(parseConciergeId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Concierge request with ID " + id + " not found."));

        if (!concierge.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Concierge request with ID " + id + " not found.");
        }
        if (concierge.getAssignedStaff() == null || !concierge.getAssignedStaff().getId().equals(user.getId())) {
            throw new BadRequestException("This request is not assigned to you.");
        }

        ConciergeRequest.RequestStatus newStatus;
        try {
            newStatus = ConciergeRequest.RequestStatus.valueOf(request.getStatus().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid status: " + request.getStatus());
        }

        concierge.setStatus(newStatus);
        concierge = conciergeRequestRepository.save(concierge);

        Notification notification = Notification.builder()
                .user(concierge.getUser())
                .title("Concierge Update: " + newStatus.name())
                .message("Your " + concierge.getRequestType().name().toLowerCase().replace('_', ' ')
                        + " request has been updated: " + concierge.getDescription())
                .type(Notification.NotificationType.INFO)
                .isRead(false)
                .referenceType("concierge")
                .referenceId(concierge.getId())
                .superAdminId(tenantId)
                .build();
        notificationRepository.save(notification);

        return toConciergeStaffResponse(concierge);
    }

    @Transactional
    public ConciergeStaffResponse updateConciergeNotes(User user, String id, ConciergeStaffNotesRequest request) {
        Long tenantId = getTenantId(user);
        ConciergeRequest concierge = conciergeRequestRepository.findById(parseConciergeId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Concierge request with ID " + id + " not found."));

        if (!concierge.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Concierge request with ID " + id + " not found.");
        }
        if (concierge.getAssignedStaff() == null || !concierge.getAssignedStaff().getId().equals(user.getId())) {
            throw new BadRequestException("This request is not assigned to you.");
        }

        concierge.setStaffNotes(request.getNotes());
        concierge = conciergeRequestRepository.save(concierge);

        return toConciergeStaffResponse(concierge);
    }

    private ConciergeStaffResponse toConciergeStaffResponse(ConciergeRequest c) {
        return ConciergeStaffResponse.builder()
                .id(String.valueOf(c.getId()))
                .userId(String.valueOf(c.getUser().getId()))
                .userName(c.getUser().getName() != null ? c.getUser().getName() : "")
                .requestType(c.getRequestType().name())
                .description(c.getDescription())
                .status(c.getStatus().name())
                .preferredDateTime(c.getPreferredDateTime() != null ? c.getPreferredDateTime().format(ISO_FMT) : null)
                .staffNotes(c.getStaffNotes())
                .createdAt(c.getCreatedAt() != null ? c.getCreatedAt().format(ISO_FMT) : null)
                .updatedAt(c.getUpdatedAt() != null ? c.getUpdatedAt().format(ISO_FMT) : null)
                .build();
    }

    private Long parseConciergeId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException | NullPointerException e) {
            throw new ResourceNotFoundException("Concierge request with ID " + id + " not found.");
        }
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
