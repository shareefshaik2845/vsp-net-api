package com.vspnest.admin;

import com.vspnest.admin.dto.*;
import com.vspnest.booking.Booking;
import com.vspnest.booking.BookingRepository;
import com.vspnest.booking.CalendarBlock;
import com.vspnest.booking.CalendarBlockRepository;
import com.vspnest.common.exception.BadRequestException;
import com.vspnest.common.exception.ResourceNotFoundException;
import com.vspnest.coupon.Coupon;
import com.vspnest.coupon.CouponRepository;
import com.vspnest.notification.Notification;
import com.vspnest.notification.NotificationRepository;
import com.vspnest.ota.OTAConfig;
import com.vspnest.ota.OTAConfigRepository;
import com.vspnest.pricing.PricingRule;
import com.vspnest.pricing.PricingRuleRepository;
import com.vspnest.property.Property;
import com.vspnest.property.PropertyImage;
import com.vspnest.property.PropertyRepository;
import com.vspnest.settings.AppSettings;
import com.vspnest.settings.AppSettingsRepository;
import com.vspnest.user.Role;
import com.vspnest.user.User;
import com.vspnest.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final Map<OTAConfig.OTAPlatform, String> OTA_PLATFORM_LABELS = Map.of(
            OTAConfig.OTAPlatform.AIRBNB, "Airbnb",
            OTAConfig.OTAPlatform.BOOKING_COM, "Booking.com",
            OTAConfig.OTAPlatform.EXPEDIA, "Expedia",
            OTAConfig.OTAPlatform.AGODA, "Agoda",
            OTAConfig.OTAPlatform.VRBO, "Vrbo");

    private static final Integer APP_SETTINGS_ID = 1;

    private final Map<String, RoomStatusResponse> roomStore = new ConcurrentHashMap<>();
    private boolean roomsInitialized = false;

    private void ensureRooms() {
        if (roomsInitialized) return;
        synchronized (this) {
            if (roomsInitialized) return;
            List<Property> properties = propertyRepository.findAll();
            AtomicInteger roomIdx = new AtomicInteger(1);
            String now = LocalDateTime.now().format(ISO_FMT);
            for (Property p : properties) {
                for (int i = 1; i <= 4; i++) {
                    String id = "RM-" + p.getId() + "-" + i;
                    String[] statuses = {"CLEAN", "CLEANING", "DIRTY", "CLEAN"};
                    String[] staff = {"Ramesh Naidu", "Sita Devamma", null, "Ramesh Naidu"};
                    String[] notes = {
                            "Ready for guest check-in",
                            "Scented eucalyptus oil replenishment in progress",
                            "Requires deep sanitization after checkout",
                            "All amenities verified and restocked"
                    };
                    int idx = (i - 1) % statuses.length;
                    roomStore.put(id, RoomStatusResponse.builder()
                            .id(id)
                            .name(p.getName() + " - Suite " + roomIdx.getAndIncrement())
                            .status(statuses[idx])
                            .assignedStaff(staff[idx])
                            .notes(notes[idx])
                            .lastUpdated(now)
                            .build());
                }
            }
            roomsInitialized = true;
        }
    }

    private final PropertyRepository propertyRepository;
    private final BookingRepository bookingRepository;
    private final CalendarBlockRepository calendarBlockRepository;
    private final PricingRuleRepository pricingRuleRepository;
    private final CouponRepository couponRepository;
    private final OTAConfigRepository otaConfigRepository;
    private final NotificationRepository notificationRepository;
    private final AppSettingsRepository appSettingsRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // ==================== Dashboard ====================

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        List<Booking> allBookings = bookingRepository.findAll();

        long activeCount = allBookings.stream()
                .filter(b -> b.getStatus() == Booking.BookingStatus.CONFIRMED
                        || b.getStatus() == Booking.BookingStatus.CHECKED_IN)
                .count();

        LocalDate today = LocalDate.now();
        long todayCheckouts = allBookings.stream()
                .filter(b -> today.equals(b.getCheckOutDate()))
                .count();

        List<CalendarEvent> upcomingEvents = allBookings.stream()
                .map(b -> {
                    Property property = b.getProperty();
                    return CalendarEvent.builder()
                            .id(String.valueOf(b.getId()))
                            .propertyId(property != null ? String.valueOf(property.getId()) : null)
                            .propertyName(property != null ? property.getName() : null)
                            .guestName(b.getUser() != null ? b.getUser().getName() : null)
                            .checkIn(b.getCheckInDate() != null ? b.getCheckInDate().format(DATE_FMT) : null)
                            .checkOut(b.getCheckOutDate() != null ? b.getCheckOutDate().format(DATE_FMT) : null)
                            .status(b.getStatus() != null ? b.getStatus().name() : null)
                            .type("booking")
                            .build();
                })
                .collect(Collectors.toList());

        List<ActivityItem> recentActivity = notificationRepository.findAll().stream()
                .sorted(Comparator.comparing(Notification::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(n -> ActivityItem.builder()
                        .id(String.valueOf(n.getId()))
                        .action(n.getType() != null ? n.getType().name() : null)
                        .description(n.getMessage())
                        .timestamp(n.getCreatedAt() != null ? n.getCreatedAt().format(ISO_FMT) : null)
                        .type(n.getType() != null ? n.getType().name() : null)
                        .build())
                .collect(Collectors.toList());

        return DashboardResponse.builder()
                .totalBookings((int) bookingRepository.count())
                .activeBookings((int) activeCount)
                .pendingCheckIns(3)
                .pendingCheckOuts(2)
                .todayCheckouts((int) todayCheckouts)
                .revenueToday(new BigDecimal("125000.00"))
                .revenueThisMonth(new BigDecimal("1850000.00"))
                .occupancyRate(72.5)
                .averageRating(4.6)
                .reviewsCount(128)
                .upcomingEvents(upcomingEvents)
                .recentActivity(recentActivity)
                .build();
    }

    // ==================== Properties ====================

    @Transactional(readOnly = true)
    public List<PropertyListItem> getProperties() {
        Long activePropertyId = getActiveSettings().getActiveProperty() != null
                ? getActiveSettings().getActiveProperty().getId()
                : null;

        return propertyRepository.findAll().stream()
                .map(p -> mapProperty(p, activePropertyId))
                .collect(Collectors.toList());
    }

    @Transactional
    public PropertyListItem activateProperty(String id) {
        Long propertyId = parseId(id);
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));

        AppSettings settings = getActiveSettings();
        settings.setActiveProperty(property);
        appSettingsRepository.save(settings);

        return mapProperty(property, property.getId());
    }

    // ==================== Bookings ====================

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookings() {
        return bookingRepository.findAll().stream()
                .sorted(Comparator.comparing(Booking::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::mapBooking)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(String id) {
        Booking booking = findBookingOrThrow(id);
        return mapBooking(booking);
    }

    @Transactional
    public BookingResponse createBooking(BookingResponse request) {
        Property property = findPropertyOrThrow(request.getPropertyId());
        User guestUser = resolveGuestUser(request);

        Booking.BookingStatus status = parseBookingStatus(request.getStatus(), Booking.BookingStatus.PENDING);

        Booking booking = Booking.builder()
                .user(guestUser)
                .property(property)
                .checkInDate(parseLocalDate(request.getCheckInDate(), "checkInDate"))
                .checkOutDate(parseLocalDate(request.getCheckOutDate(), "checkOutDate"))
                .guestsCount(request.getGuestsCount())
                .totalAmount(request.getTotalAmount())
                .status(status)
                .specialRequests(request.getSpecialRequests())
                .otaPlatform(request.getOtaPlatform())
                .otaBookingRef(request.getOtaBookingRef())
                .discountAmount(request.getDiscountAmount())
                .build();

        booking = bookingRepository.save(booking);

        createSystemNotification(
                "New Booking Created",
                "Booking " + booking.getId() + " for " + guestUser.getName() + " has been created.",
                Notification.NotificationType.BOOKING,
                "booking",
                booking.getId());

        return mapBooking(booking);
    }

    @Transactional
    public BookingResponse updateBookingStatus(String id, BookingUpdateStatusRequest request) {
        Booking booking = findBookingOrThrow(id);

        List<String> validStatuses = Arrays.asList("CONFIRMED", "CHECKED_IN", "CHECKED_OUT", "CANCELLED");
        String requested = request.getStatus() != null ? request.getStatus().toUpperCase() : null;
        if (requested == null || !validStatuses.contains(requested)) {
            throw new BadRequestException("Invalid status. Must be one of: " + String.join(",", validStatuses));
        }

        booking.setStatus(Booking.BookingStatus.valueOf(requested));
        booking = bookingRepository.save(booking);
        return mapBooking(booking);
    }

    // ==================== Calendar Blocks ====================

    @Transactional(readOnly = true)
    public List<CalendarBlockResponse> getCalendarBlocks(String propertyId, Integer month, Integer year) {
        List<CalendarBlock> blocks;
        if (propertyId != null) {
            blocks = calendarBlockRepository.findByPropertyIdOrderByStartDateAsc(parseId(propertyId));
        } else {
            blocks = calendarBlockRepository.findAll();
        }

        return blocks.stream()
                .filter(b -> {
                    if (month == null || year == null || b.getStartDate() == null) return true;
                    return b.getStartDate().getMonthValue() == month && b.getStartDate().getYear() == year;
                })
                .map(this::mapCalendarBlock)
                .collect(Collectors.toList());
    }

    @Transactional
    public CalendarBlockResponse createCalendarBlock(CalendarBlockCreateRequest request) {
        LocalDate startDate = parseLocalDate(request.getStartDate(), "startDate");
        LocalDate endDate = parseLocalDate(request.getEndDate(), "endDate");

        if (startDate.compareTo(endDate) > 0) {
            throw new BadRequestException("End date must be after start date.");
        }

        Property property = findPropertyOrThrow(request.getPropertyId());

        List<CalendarBlock> overlaps = calendarBlockRepository.findOverlappingBlocks(
                property.getId(), startDate, endDate);
        if (!overlaps.isEmpty()) {
            throw new BadRequestException("OVERLAP_CONFLICT: Overlap with existing block " + overlaps.get(0).getId());
        }

        CalendarBlock.BlockType blockType = parseBlockType(request.getBlockType());

        CalendarBlock block = CalendarBlock.builder()
                .property(property)
                .startDate(startDate)
                .endDate(endDate)
                .reason(request.getReason())
                .blockType(blockType)
                .build();

        block = calendarBlockRepository.save(block);

        createSystemNotification(
                "Calendar Dates Isolated",
                "Blocked dates " + request.getStartDate() + " to " + request.getEndDate()
                        + " due to " + blockType.name() + ".",
                Notification.NotificationType.SYSTEM,
                "calendar_block",
                block.getId());

        return mapCalendarBlock(block);
    }

    @Transactional
    public Map<String, Object> deleteCalendarBlock(String id) {
        Long blockId = parseId(id);
        CalendarBlock block = calendarBlockRepository.findById(blockId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        calendarBlockRepository.delete(block);

        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("removedAt", LocalDateTime.now().format(ISO_FMT));
        return data;
    }

    // ==================== Pricing Rules ====================

    @Transactional(readOnly = true)
    public List<PricingRuleResponse> getPricingRules(String propertyId) {
        List<PricingRule> rules = propertyId != null
                ? pricingRuleRepository.findByPropertyId(parseId(propertyId))
                : pricingRuleRepository.findAll();

        return rules.stream().map(this::mapPricingRule).collect(Collectors.toList());
    }

    @Transactional
    public PricingRuleResponse createPricingRule(PricingRuleCreateRequest request) {
        Property property = findPropertyOrThrow(request.getPropertyId());

        PricingRule rule = PricingRule.builder()
                .property(property)
                .name(request.getName())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .weekdayPrice(request.getWeekdayPrice())
                .weekendPrice(request.getWeekendPrice())
                .multiplier(request.getMultiplier() != null ? BigDecimal.valueOf(request.getMultiplier()) : null)
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();

        rule = pricingRuleRepository.save(rule);
        return mapPricingRule(rule);
    }

    @Transactional
    public PricingRuleResponse updatePricingRule(String id, PricingRuleUpdateRequest request) {
        PricingRule rule = pricingRuleRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));

        if (request.getName() != null) rule.setName(request.getName());
        if (request.getStartDate() != null) rule.setStartDate(request.getStartDate());
        if (request.getEndDate() != null) rule.setEndDate(request.getEndDate());
        if (request.getWeekdayPrice() != null) rule.setWeekdayPrice(request.getWeekdayPrice());
        if (request.getWeekendPrice() != null) rule.setWeekendPrice(request.getWeekendPrice());
        if (request.getMultiplier() != null) rule.setMultiplier(BigDecimal.valueOf(request.getMultiplier()));
        if (request.getIsActive() != null) rule.setIsActive(request.getIsActive());

        rule = pricingRuleRepository.save(rule);
        return mapPricingRule(rule);
    }

    @Transactional
    public void deletePricingRule(String id) {
        Long ruleId = parseId(id);
        if (!pricingRuleRepository.existsById(ruleId)) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
        pricingRuleRepository.deleteById(ruleId);
    }

    // ==================== Coupons ====================

    @Transactional(readOnly = true)
    public List<CouponResponse> getCoupons() {
        return couponRepository.findAll().stream().map(this::mapCoupon).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CouponResponse getCoupon(String id) {
        Coupon coupon = couponRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        return mapCoupon(coupon);
    }

    @Transactional
    public CouponResponse createCoupon(CouponCreateRequest request) {
        if (couponRepository.findByCode(request.getCode()).isPresent()) {
            throw new BadRequestException("DUPLICATE_COUPON_CODE: Coupon code '" + request.getCode() + "' already exists.");
        }

        Coupon coupon = Coupon.builder()
                .code(request.getCode())
                .description(request.getDescription())
                .discountType(parseDiscountType(request.getDiscountType()))
                .discountValue(request.getDiscountValue())
                .minBookingAmount(request.getMinBookingAmount())
                .maxDiscount(request.getMaxDiscount())
                .usageLimit(request.getUsageLimit())
                .usedCount(0)
                .isActive(true)
                .validFrom(parseLocalDate(request.getValidFrom(), "validFrom").atStartOfDay())
                .validUntil(parseLocalDate(request.getValidUntil(), "validUntil").atStartOfDay())
                .build();

        coupon = couponRepository.save(coupon);
        return mapCoupon(coupon);
    }

    @Transactional
    public CouponResponse updateCoupon(String id, CouponUpdateRequest request) {
        Coupon coupon = couponRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));

        if (request.getDescription() != null) coupon.setDescription(request.getDescription());
        if (request.getDiscountType() != null) coupon.setDiscountType(parseDiscountType(request.getDiscountType()));
        if (request.getDiscountValue() != null) coupon.setDiscountValue(request.getDiscountValue());
        if (request.getMinBookingAmount() != null) coupon.setMinBookingAmount(request.getMinBookingAmount());
        if (request.getMaxDiscount() != null) coupon.setMaxDiscount(request.getMaxDiscount());
        if (request.getUsageLimit() != null) coupon.setUsageLimit(request.getUsageLimit());
        if (request.getIsActive() != null) coupon.setIsActive(request.getIsActive());
        if (request.getValidFrom() != null) coupon.setValidFrom(parseLocalDate(request.getValidFrom(), "validFrom").atStartOfDay());
        if (request.getValidUntil() != null) coupon.setValidUntil(parseLocalDate(request.getValidUntil(), "validUntil").atStartOfDay());

        coupon = couponRepository.save(coupon);
        return mapCoupon(coupon);
    }

    @Transactional
    public void deleteCoupon(String id) {
        Long couponId = parseId(id);
        if (!couponRepository.existsById(couponId)) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
        couponRepository.deleteById(couponId);
    }

    // ==================== OTA Channels ====================

    @Transactional(readOnly = true)
    public List<OTAChannelResponse> getOTAChannels() {
        return otaConfigRepository.findAll().stream().map(this::mapOTA).collect(Collectors.toList());
    }

    @Transactional
    public OTAChannelResponse updateOTASync(String id) {
        OTAConfig channel = otaConfigRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));

        if (!Boolean.TRUE.equals(channel.getSyncEnabled())) {
            String platformLabel = OTA_PLATFORM_LABELS.getOrDefault(channel.getPlatform(),
                    channel.getPlatform() != null ? channel.getPlatform().name() : "channel");
            throw new BadRequestException("SYNC_DISABLED: Cannot sync " + platformLabel
                    + ". Sync is currently disabled. Enable it first.");
        }

        channel.setLastSyncAt(LocalDateTime.now());
        channel = otaConfigRepository.save(channel);
        return mapOTA(channel);
    }

    // ==================== Notifications ====================

    @Transactional(readOnly = true)
    public Map<String, Object> getNotifications() {
        List<Notification> all = notificationRepository.findAll().stream()
                .sorted(Comparator.comparing(Notification::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

        long unreadCount = all.stream().filter(n -> !Boolean.TRUE.equals(n.getIsRead())).count();

        Map<String, Object> result = new HashMap<>();
        result.put("notifications", all.stream().map(this::mapNotification).collect(Collectors.toList()));
        result.put("unreadCount", (int) unreadCount);
        return result;
    }

    @Transactional
    public NotificationResponse createNotification(NotificationCreateRequest request) {
        User targetUser = request.getUserId() != null
                ? userRepository.findById(request.getUserId())
                        .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + request.getUserId() + " not found."))
                : resolveSystemUser();

        Long referenceId = null;
        if (request.getReferenceId() != null && !request.getReferenceId().isBlank()) {
            try {
                referenceId = Long.parseLong(request.getReferenceId());
            } catch (NumberFormatException e) {
                throw new BadRequestException("Invalid referenceId: " + request.getReferenceId());
            }
        }

        Notification notification = Notification.builder()
                .user(targetUser)
                .title(request.getTitle())
                .message(request.getMessage())
                .type(parseNotificationType(request.getType()))
                .isRead(false)
                .referenceType(request.getReferenceType())
                .referenceId(referenceId)
                .build();

        notification = notificationRepository.save(notification);
        return mapNotification(notification);
    }

    @Transactional
    public NotificationResponse markAsRead(String id) {
        Notification notification = notificationRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        notification.setIsRead(true);
        notification = notificationRepository.save(notification);
        return mapNotification(notification);
    }

    @Transactional
    public void markAllAsRead() {
        List<Notification> all = notificationRepository.findAll();
        all.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(all);
    }

    @Transactional
    public void markMultipleAsRead(MarkReadRequest request) {
        if (request.getNotificationIds() == null) return;

        for (String idStr : request.getNotificationIds()) {
            Long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                continue;
            }
            notificationRepository.findById(id).ifPresent(n -> {
                n.setIsRead(true);
                notificationRepository.save(n);
            });
        }
    }

    @Transactional
    public void deleteNotification(String id) {
        Long notificationId = parseId(id);
        if (!notificationRepository.existsById(notificationId)) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
        notificationRepository.deleteById(notificationId);
    }

    // ==================== Room Status ====================

    @Transactional(readOnly = true)
    public List<RoomStatusResponse> getRooms(String propertyId) {
        ensureRooms();
        if (propertyId != null) {
            String prefix = "RM-" + propertyId + "-";
            return roomStore.values().stream()
                    .filter(r -> r.getId().startsWith(prefix))
                    .collect(Collectors.toList());
        }
        return List.copyOf(roomStore.values());
    }

    @Transactional
    public RoomStatusResponse updateRoomStatus(String id, RoomStatusUpdateRequest request) {
        ensureRooms();
        RoomStatusResponse existing = roomStore.get(id);
        if (existing == null) {
            throw new ResourceNotFoundException("Room with ID " + id + " not found.");
        }
        RoomStatusResponse updated = RoomStatusResponse.builder()
                .id(existing.getId())
                .name(existing.getName())
                .status(request.getStatus() != null ? request.getStatus() : existing.getStatus())
                .assignedStaff(request.getAssignedStaff() != null ? request.getAssignedStaff() : existing.getAssignedStaff())
                .notes(request.getNotes() != null ? request.getNotes() : existing.getNotes())
                .lastUpdated(LocalDateTime.now().format(ISO_FMT))
                .build();
        roomStore.put(id, updated);
        return updated;
    }

    // ==================== Helpers: id parsing ====================

    private Long parseId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException | NullPointerException e) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
    }

    private LocalDate parseLocalDate(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("Missing required date field: " + fieldName);
        }
        try {
            return LocalDate.parse(value);
        } catch (Exception e) {
            throw new BadRequestException("Invalid date format for " + fieldName + ": " + value);
        }
    }

    private Property findPropertyOrThrow(String propertyId) {
        Long id = parseId(propertyId);
        return propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + propertyId + " not found."));
    }

    private Booking findBookingOrThrow(String id) {
        return bookingRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
    }

    private AppSettings getActiveSettings() {
        return appSettingsRepository.findById(APP_SETTINGS_ID)
                .orElseThrow(() -> new IllegalStateException("AppSettings singleton row (id=1) not found."));
    }

    // ==================== Helpers: enum parsing ====================

    private Booking.BookingStatus parseBookingStatus(String status, Booking.BookingStatus defaultStatus) {
        if (status == null || status.isBlank()) return defaultStatus;
        try {
            return Booking.BookingStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid status: " + status);
        }
    }

    private CalendarBlock.BlockType parseBlockType(String blockType) {
        if (blockType == null || blockType.isBlank()) {
            return CalendarBlock.BlockType.BLOCKED;
        }
        try {
            return CalendarBlock.BlockType.valueOf(blockType.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid blockType. Must be one of: MAINTENANCE, BLOCKED, OTA_BOOKED");
        }
    }

    private Coupon.DiscountType parseDiscountType(String discountType) {
        try {
            return Coupon.DiscountType.valueOf(discountType.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new BadRequestException("Invalid discountType. Must be one of: PERCENTAGE, FIXED");
        }
    }

    private Notification.NotificationType parseNotificationType(String type) {
        if (type == null || type.isBlank()) return Notification.NotificationType.INFO;
        try {
            return Notification.NotificationType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid notification type: " + type);
        }
    }

    // ==================== Helpers: guest / system user resolution ====================

    private User resolveGuestUser(BookingResponse request) {
        String email = request.getGuestEmail();
        if (email != null && !email.isBlank()) {
            Optional<User> existing = userRepository.findByEmail(email);
            if (existing.isPresent()) return existing.get();
        }

        if (request.getGuestId() != null) {
            try {
                Long guestId = Long.parseLong(request.getGuestId());
                Optional<User> byId = userRepository.findById(guestId);
                if (byId.isPresent()) return byId.get();
            } catch (NumberFormatException ignored) {
                // fall through to creating a new lightweight user
            }
        }

        String placeholderEmail = (email != null && !email.isBlank())
                ? email
                : "guest+" + UUID.randomUUID() + "@vspnest.com";

        User newUser = User.builder()
                .name(request.getGuestName() != null ? request.getGuestName() : "Guest")
                .email(placeholderEmail)
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .phone(request.getGuestPhone())
                .role(Role.CUSTOMER)
                .isActive(true)
                .build();

        return userRepository.save(newUser);
    }

    private User resolveSystemUser() {
        List<User> superAdmins = userRepository.findByRole(Role.SUPER_ADMIN);
        if (!superAdmins.isEmpty()) return superAdmins.get(0);

        List<User> admins = userRepository.findByRole(Role.ADMIN);
        if (!admins.isEmpty()) return admins.get(0);

        throw new IllegalStateException("No SUPER_ADMIN or ADMIN user found to associate system notifications with.");
    }

    private void createSystemNotification(String title, String message, Notification.NotificationType type,
                                           String referenceType, Long referenceId) {
        Notification notification = Notification.builder()
                .user(resolveSystemUser())
                .title(title)
                .message(message)
                .type(type)
                .isRead(false)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .build();

        notificationRepository.save(notification);
    }

    // ==================== Mapping helpers ====================

    private PropertyListItem mapProperty(Property property, Long activePropertyId) {
        String image = null;
        List<PropertyImage> images = property.getImages();
        if (images != null && !images.isEmpty()) {
            image = images.stream()
                    .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                    .map(PropertyImage::getImageUrl)
                    .findFirst()
                    .orElseGet(() -> images.stream()
                            .sorted(Comparator.comparing(PropertyImage::getSortOrder,
                                    Comparator.nullsLast(Integer::compareTo)))
                            .map(PropertyImage::getImageUrl)
                            .findFirst()
                            .orElse(null));
        }

        return PropertyListItem.builder()
                .id(String.valueOf(property.getId()))
                .name(property.getName())
                .tagline(property.getTagline())
                .location(property.getLocation())
                .image(image)
                .isActive(property.getIsActive())
                .currentProperty(activePropertyId != null && activePropertyId.equals(property.getId()))
                .build();
    }

    private BookingResponse mapBooking(Booking booking) {
        User user = booking.getUser();
        Property property = booking.getProperty();

        return BookingResponse.builder()
                .id(String.valueOf(booking.getId()))
                .propertyId(property != null ? String.valueOf(property.getId()) : null)
                .propertyName(property != null ? property.getName() : null)
                .guestId(user != null ? String.valueOf(user.getId()) : null)
                .guestName(user != null ? user.getName() : null)
                .guestEmail(user != null ? user.getEmail() : null)
                .guestPhone(user != null ? user.getPhone() : null)
                .checkInDate(booking.getCheckInDate() != null ? booking.getCheckInDate().format(DATE_FMT) : null)
                .checkOutDate(booking.getCheckOutDate() != null ? booking.getCheckOutDate().format(DATE_FMT) : null)
                .guestsCount(booking.getGuestsCount())
                .totalAmount(booking.getTotalAmount())
                .status(booking.getStatus() != null ? booking.getStatus().name() : null)
                .specialRequests(booking.getSpecialRequests())
                .otaPlatform(booking.getOtaPlatform())
                .otaBookingRef(booking.getOtaBookingRef())
                .discountAmount(booking.getDiscountAmount())
                .createdAt(booking.getCreatedAt() != null ? booking.getCreatedAt().format(ISO_FMT) : null)
                .updatedAt(booking.getUpdatedAt() != null ? booking.getUpdatedAt().format(ISO_FMT) : null)
                .build();
    }

    private CalendarBlockResponse mapCalendarBlock(CalendarBlock block) {
        Property property = block.getProperty();

        return CalendarBlockResponse.builder()
                .id(String.valueOf(block.getId()))
                .propertyId(property != null ? String.valueOf(property.getId()) : null)
                .propertyName(property != null ? property.getName() : null)
                .startDate(block.getStartDate() != null ? block.getStartDate().format(DATE_FMT) : null)
                .endDate(block.getEndDate() != null ? block.getEndDate().format(DATE_FMT) : null)
                .reason(block.getReason())
                .blockType(block.getBlockType() != null ? block.getBlockType().name() : null)
                .createdAt(block.getCreatedAt() != null ? block.getCreatedAt().format(ISO_FMT) : null)
                .build();
    }

    private PricingRuleResponse mapPricingRule(PricingRule rule) {
        Property property = rule.getProperty();

        return PricingRuleResponse.builder()
                .id(String.valueOf(rule.getId()))
                .propertyId(property != null ? String.valueOf(property.getId()) : null)
                .propertyName(property != null ? property.getName() : null)
                .name(rule.getName())
                .startDate(rule.getStartDate())
                .endDate(rule.getEndDate())
                .weekdayPrice(rule.getWeekdayPrice())
                .weekendPrice(rule.getWeekendPrice())
                .multiplier(rule.getMultiplier() != null ? rule.getMultiplier().doubleValue() : null)
                .isActive(rule.getIsActive())
                .build();
    }

    private CouponResponse mapCoupon(Coupon coupon) {
        return CouponResponse.builder()
                .id(String.valueOf(coupon.getId()))
                .code(coupon.getCode())
                .description(coupon.getDescription())
                .discountType(coupon.getDiscountType() != null ? coupon.getDiscountType().name() : null)
                .discountValue(coupon.getDiscountValue())
                .minBookingAmount(coupon.getMinBookingAmount())
                .maxDiscount(coupon.getMaxDiscount())
                .usageLimit(coupon.getUsageLimit())
                .usedCount(coupon.getUsedCount())
                .isActive(coupon.getIsActive())
                .validFrom(coupon.getValidFrom() != null ? coupon.getValidFrom().toLocalDate().format(DATE_FMT) : null)
                .validUntil(coupon.getValidUntil() != null ? coupon.getValidUntil().toLocalDate().format(DATE_FMT) : null)
                .createdAt(coupon.getCreatedAt() != null ? coupon.getCreatedAt().format(ISO_FMT) : null)
                .build();
    }

    private OTAChannelResponse mapOTA(OTAConfig config) {
        String platformLabel = config.getPlatform() != null
                ? OTA_PLATFORM_LABELS.getOrDefault(config.getPlatform(), config.getPlatform().name())
                : null;

        return OTAChannelResponse.builder()
                .id(String.valueOf(config.getId()))
                .platform(platformLabel)
                .isConnected(config.getIsConnected())
                .syncEnabled(config.getSyncEnabled())
                .lastSyncAt(config.getLastSyncAt() != null ? config.getLastSyncAt().format(ISO_FMT) : null)
                .conflictsCount(0)
                .build();
    }

    private NotificationResponse mapNotification(Notification notification) {
        return NotificationResponse.builder()
                .id(String.valueOf(notification.getId()))
                .title(notification.getTitle())
                .message(notification.getMessage())
                .type(notification.getType() != null ? notification.getType().name() : null)
                .isRead(notification.getIsRead())
                .referenceType(notification.getReferenceType())
                .referenceId(notification.getReferenceId() != null ? String.valueOf(notification.getReferenceId()) : null)
                .createdAt(notification.getCreatedAt() != null ? notification.getCreatedAt().format(ISO_FMT) : null)
                .build();
    }
}
