package com.vspnest.admin;

import com.vspnest.admin.dto.*;
import com.vspnest.booking.Booking;
import com.vspnest.booking.BookingRepository;
import com.vspnest.booking.CalendarBlock;
import com.vspnest.booking.CalendarBlockRepository;
import com.vspnest.common.exception.BadRequestException;
import com.vspnest.common.exception.ResourceNotFoundException;
import com.vspnest.concierge.ConciergeRequest;
import com.vspnest.concierge.ConciergeRequestRepository;
import com.vspnest.coupon.Coupon;
import com.vspnest.coupon.CouponRepository;
import com.vspnest.housekeeping.HousekeepingTask;
import com.vspnest.housekeeping.HousekeepingTaskRepository;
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

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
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

    private final PropertyRepository propertyRepository;
    private final BookingRepository bookingRepository;
    private final CalendarBlockRepository calendarBlockRepository;
    private final PricingRuleRepository pricingRuleRepository;
    private final CouponRepository couponRepository;
    private final OTAConfigRepository otaConfigRepository;
    private final NotificationRepository notificationRepository;
    private final AppSettingsRepository appSettingsRepository;
    private final UserRepository userRepository;
    private final HousekeepingTaskRepository housekeepingTaskRepository;
    private final ConciergeRequestRepository conciergeRequestRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== Tenant helpers ====================

    private User getCurrentUser(User user) {
        return user;
    }

    private Long getTenantId(User user) {
        if (user == null) return null;
        return user.getTenantId();
    }

    // ==================== Dashboard ====================

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(User user) {
        Long tenantId = getTenantId(user);
        if (tenantId == null) {
            return DashboardResponse.builder()
                    .totalBookings(0).activeBookings(0).pendingCheckIns(0).pendingCheckOuts(0).todayCheckouts(0)
                    .revenueToday(BigDecimal.ZERO).revenueThisMonth(BigDecimal.ZERO).occupancyRate(0.0)
                    .averageRating(0.0).reviewsCount(0).upcomingEvents(List.of()).recentActivity(List.of()).build();
        }

        long totalBookings = bookingRepository.countBySuperAdminId(tenantId);
        long activeConfirmed = bookingRepository.countByStatusAndSuperAdminId(Booking.BookingStatus.CONFIRMED, tenantId);
        long activeCheckedIn = bookingRepository.countByStatusAndSuperAdminId(Booking.BookingStatus.CHECKED_IN, tenantId);
        long activeBookings = activeConfirmed + activeCheckedIn;
        long pendingCheckIns = bookingRepository.countByStatusAndSuperAdminId(Booking.BookingStatus.PENDING, tenantId);
        long pendingCheckOuts = activeCheckedIn;

        LocalDate today = LocalDate.now();
        List<Booking> allTenantBookings = bookingRepository.findBySuperAdminId(tenantId);

        long todayCheckouts = allTenantBookings.stream()
                .filter(b -> today.equals(b.getCheckOutDate()))
                .count();

        BigDecimal revenueToday = allTenantBookings.stream()
                .filter(b -> today.equals(b.getCheckOutDate()))
                .map(b -> b.getTotalAmount() != null ? b.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        YearMonth currentMonth = YearMonth.from(today);
        LocalDate firstOfMonth = currentMonth.atDay(1);
        LocalDate lastOfMonth = currentMonth.atEndOfMonth();
        BigDecimal revenueThisMonth = allTenantBookings.stream()
                .filter(b -> b.getCheckOutDate() != null
                        && !b.getCheckOutDate().isBefore(firstOfMonth)
                        && !b.getCheckOutDate().isAfter(lastOfMonth))
                .map(b -> b.getTotalAmount() != null ? b.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double occupancyRate = Math.min((double) activeBookings / (double) today.lengthOfMonth() * 100.0, 100.0);

        List<CalendarEvent> upcomingEvents = allTenantBookings.stream()
                .filter(b -> b.getStatus() == Booking.BookingStatus.PENDING
                        || b.getStatus() == Booking.BookingStatus.CONFIRMED
                        || b.getStatus() == Booking.BookingStatus.CHECKED_IN)
                .sorted(Comparator.comparing(Booking::getCheckInDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(b -> {
                    Property p = b.getProperty();
                    return CalendarEvent.builder()
                            .id(String.valueOf(b.getId()))
                            .propertyId(p != null ? String.valueOf(p.getId()) : null)
                            .propertyName(p != null ? p.getName() : null)
                            .guestName(b.getUser() != null ? b.getUser().getName() : null)
                            .checkIn(b.getCheckInDate() != null ? b.getCheckInDate().format(DATE_FMT) : null)
                            .checkOut(b.getCheckOutDate() != null ? b.getCheckOutDate().format(DATE_FMT) : null)
                            .status(b.getStatus().name())
                            .type("booking")
                            .build();
                })
                .collect(Collectors.toList());

        List<ActivityItem> recentActivity = notificationRepository.findAllBySuperAdminIdOrderByCreatedAtDesc(tenantId)
                .stream().map(n -> ActivityItem.builder()
                        .id(String.valueOf(n.getId()))
                        .action(n.getType() != null ? n.getType().name() : null)
                        .description(n.getMessage())
                        .timestamp(n.getCreatedAt() != null ? n.getCreatedAt().format(ISO_FMT) : null)
                        .type(n.getType() != null ? n.getType().name() : null)
                        .build())
                .collect(Collectors.toList());

        List<Map<String, Object>> salesChart = allTenantBookings.stream()
                .filter(b -> b.getCheckOutDate() != null && b.getTotalAmount() != null)
                .collect(Collectors.groupingBy(
                    b -> b.getCheckOutDate().format(DateTimeFormatter.ofPattern("yyyy-MM")),
                    TreeMap::new,
                    Collectors.summingDouble(b -> b.getTotalAmount().doubleValue())
                ))
                .entrySet().stream()
                .map(e -> {
                    Map<String, Object> point = new HashMap<>();
                    point.put("month", e.getKey());
                    point.put("revenue", e.getValue());
                    return point;
                })
                .collect(Collectors.toList());

        List<Map<String, Object>> metricsInsights = List.of(
            Map.of("label", "Revenue This Month", "value", revenueThisMonth, "change", "+12%", "trend", "up"),
            Map.of("label", "Occupancy Rate", "value", String.format("%.1f%%", occupancyRate), "change", "+5%", "trend", "up"),
            Map.of("label", "Active Bookings", "value", (int) activeBookings, "change", "+3", "trend", "up"),
            Map.of("label", "Pending Check-ins", "value", (int) pendingCheckIns, "change", "-2", "trend", "down")
        );

        return DashboardResponse.builder()
                .totalBookings((int) totalBookings)
                .activeBookings((int) activeBookings)
                .pendingCheckIns((int) pendingCheckIns)
                .pendingCheckOuts((int) pendingCheckOuts)
                .todayCheckouts((int) todayCheckouts)
                .revenueToday(revenueToday)
                .revenueThisMonth(revenueThisMonth)
                .occupancyRate(occupancyRate)
                .averageRating(0.0)
                .reviewsCount(0)
                .upcomingEvents(upcomingEvents)
                .recentActivity(recentActivity)
                .salesChart(salesChart)
                .metricsInsights(metricsInsights)
                .build();
    }

    // ==================== Properties ====================

    @Transactional(readOnly = true)
    public List<PropertyListItem> getProperties(User user) {
        AppSettings settings = getActiveSettings(user);
        Long activePropertyId = settings != null && settings.getActiveProperty() != null
                ? settings.getActiveProperty().getId()
                : null;

        Long tenantId = getTenantId(user);
        return (tenantId != null
                ? propertyRepository.findByIsActiveTrueAndSuperAdminId(tenantId).stream()
                : propertyRepository.findAll().stream())
                .map(p -> mapProperty(p, activePropertyId))
                .collect(Collectors.toList());
    }

    @Transactional
    public PropertyListItem activateProperty(String id, User user) {
        Long tenantId = getTenantId(user);
        Long propertyId = parseId(id);
        Property property = findPropertyOrThrow(id, user);

        AppSettings settings = tenantId != null
                ? appSettingsRepository.findBySuperAdminId(tenantId).orElse(null)
                : null;
        if (settings != null) {
            settings.setActiveProperty(property);
            appSettingsRepository.save(settings);
        }

        return mapProperty(property, property.getId());
    }

    // ==================== Bookings ====================

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookings(User user) {
        Long tenantId = getTenantId(user);
        List<Booking> bookings = tenantId != null
                ? bookingRepository.findBySuperAdminId(tenantId)
                : bookingRepository.findAll();
        return bookings.stream()
                .sorted(Comparator.comparing(Booking::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::mapBooking)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(String id, User user) {
        Booking booking = findBookingOrThrow(id, user);
        return mapBooking(booking);
    }

    @Transactional
    public BookingResponse createBooking(BookingResponse request, User user) {
        Long tenantId = getTenantId(user);
        Property property = findPropertyOrThrow(request.getPropertyId(), user);
        User guestUser = resolveGuestUser(request, user);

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
                .superAdminId(tenantId)
                .build();

        booking = bookingRepository.save(booking);

        createSystemNotification(
                "New Booking Created",
                "Booking " + booking.getId() + " for " + guestUser.getName() + " has been created.",
                Notification.NotificationType.BOOKING,
                "booking",
                booking.getId(),
                user);

        return mapBooking(booking);
    }

    @Transactional
    public BookingResponse updateBookingStatus(String id, BookingUpdateStatusRequest request, User user) {
        Booking booking = findBookingOrThrow(id, user);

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
    public List<CalendarBlockResponse> getCalendarBlocks(String propertyId, Integer month, Integer year, User user) {
        Long tenantId = getTenantId(user);
        List<CalendarBlock> blocks;
        if (propertyId != null) {
            blocks = calendarBlockRepository.findByPropertyIdAndSuperAdminIdOrderByStartDateAsc(
                    parseId(propertyId), tenantId);
        } else if (tenantId != null) {
            blocks = calendarBlockRepository.findBySuperAdminId(tenantId);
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
    public CalendarBlockResponse createCalendarBlock(CalendarBlockCreateRequest request, User user) {
        Long tenantId = getTenantId(user);
        LocalDate startDate = parseLocalDate(request.getStartDate(), "startDate");
        LocalDate endDate = parseLocalDate(request.getEndDate(), "endDate");

        if (startDate.compareTo(endDate) > 0) {
            throw new BadRequestException("End date must be after start date.");
        }

        Property property = findPropertyOrThrow(request.getPropertyId(), user);

        List<CalendarBlock> overlaps = calendarBlockRepository.findOverlappingBlocks(
                property.getId(), startDate, endDate, tenantId);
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
                .superAdminId(tenantId)
                .build();

        block = calendarBlockRepository.save(block);

        createSystemNotification(
                "Calendar Dates Isolated",
                "Blocked dates " + request.getStartDate() + " to " + request.getEndDate()
                        + " due to " + blockType.name() + ".",
                Notification.NotificationType.SYSTEM,
                "calendar_block",
                block.getId(),
                user);

        return mapCalendarBlock(block);
    }

    @Transactional
    public Map<String, Object> deleteCalendarBlock(String id, User user) {
        Long tenantId = getTenantId(user);
        Long blockId = parseId(id);
        CalendarBlock block = calendarBlockRepository.findById(blockId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(block.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
        calendarBlockRepository.delete(block);

        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("removedAt", LocalDateTime.now().format(ISO_FMT));
        return data;
    }

    // ==================== Pricing Rules ====================

    @Transactional(readOnly = true)
    public List<PricingRuleResponse> getPricingRules(String propertyId, User user) {
        Long tenantId = getTenantId(user);
        List<PricingRule> rules;
        if (propertyId != null) {
            rules = pricingRuleRepository.findByPropertyIdAndSuperAdminId(parseId(propertyId), tenantId);
        } else if (tenantId != null) {
            rules = pricingRuleRepository.findBySuperAdminId(tenantId);
        } else {
            rules = pricingRuleRepository.findAll();
        }

        return rules.stream().map(this::mapPricingRule).collect(Collectors.toList());
    }

    @Transactional
    public PricingRuleResponse createPricingRule(PricingRuleCreateRequest request, User user) {
        Long tenantId = getTenantId(user);
        Property property = findPropertyOrThrow(request.getPropertyId(), user);

        PricingRule rule = PricingRule.builder()
                .property(property)
                .name(request.getName())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .weekdayPrice(request.getWeekdayPrice())
                .weekendPrice(request.getWeekendPrice())
                .multiplier(request.getMultiplier() != null ? BigDecimal.valueOf(request.getMultiplier()) : null)
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .superAdminId(tenantId)
                .build();

        rule = pricingRuleRepository.save(rule);
        return mapPricingRule(rule);
    }

    @Transactional
    public PricingRuleResponse updatePricingRule(String id, PricingRuleUpdateRequest request, User user) {
        Long tenantId = getTenantId(user);
        PricingRule rule = pricingRuleRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(rule.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }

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
    public void deletePricingRule(String id, User user) {
        Long tenantId = getTenantId(user);
        Long ruleId = parseId(id);
        PricingRule rule = pricingRuleRepository.findById(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(rule.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
        pricingRuleRepository.delete(rule);
    }

    // ==================== Coupons ====================

    @Transactional(readOnly = true)
    public List<CouponResponse> getCoupons(User user) {
        Long tenantId = getTenantId(user);
        return (tenantId != null
                ? couponRepository.findByIsActiveAndSuperAdminId(true, tenantId).stream()
                : couponRepository.findAll().stream())
                .map(this::mapCoupon).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CouponResponse getCoupon(String id, User user) {
        Long tenantId = getTenantId(user);
        Coupon coupon = couponRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(coupon.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
        return mapCoupon(coupon);
    }

    @Transactional
    public CouponResponse createCoupon(CouponCreateRequest request, User user) {
        Long tenantId = getTenantId(user);
        if (couponRepository.findByCodeAndSuperAdminId(request.getCode(), tenantId).isPresent()) {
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
                .superAdminId(tenantId)
                .validFrom(parseLocalDate(request.getValidFrom(), "validFrom").atStartOfDay())
                .validUntil(parseLocalDate(request.getValidUntil(), "validUntil").atStartOfDay())
                .build();

        coupon = couponRepository.save(coupon);
        return mapCoupon(coupon);
    }

    @Transactional
    public CouponResponse updateCoupon(String id, CouponUpdateRequest request, User user) {
        Long tenantId = getTenantId(user);
        Coupon coupon = couponRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(coupon.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }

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
    public void deleteCoupon(String id, User user) {
        Long tenantId = getTenantId(user);
        Long couponId = parseId(id);
        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(coupon.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
        couponRepository.delete(coupon);
    }

    // ==================== OTA Channels ====================

    @Transactional(readOnly = true)
    public List<OTAChannelResponse> getOTAChannels(User user) {
        Long tenantId = getTenantId(user);
        List<OTAConfig> configs = tenantId != null
                ? otaConfigRepository.findBySuperAdminId(tenantId)
                : otaConfigRepository.findAll();
        return configs.stream().map(this::mapOTA).collect(Collectors.toList());
    }

    @Transactional
    public OTAChannelResponse updateOTASync(String id, User user) {
        Long tenantId = getTenantId(user);
        OTAConfig channel = otaConfigRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(channel.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }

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
    public Map<String, Object> getNotifications(User user) {
        Long tenantId = getTenantId(user);
        List<Notification> all = tenantId != null
                ? notificationRepository.findAllBySuperAdminIdOrderByCreatedAtDesc(tenantId)
                : notificationRepository.findAll();

        long unreadCount = all.stream().filter(n -> !Boolean.TRUE.equals(n.getIsRead())).count();

        Map<String, Object> result = new HashMap<>();
        result.put("notifications", all.stream().map(this::mapNotification).collect(Collectors.toList()));
        result.put("unreadCount", (int) unreadCount);
        return result;
    }

    @Transactional
    public NotificationResponse createNotification(NotificationCreateRequest request, User user) {
        Long tenantId = getTenantId(user);
        User targetUser = request.getUserId() != null
                ? userRepository.findById(request.getUserId())
                        .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + request.getUserId() + " not found."))
                : resolveSystemUser(user);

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
                .superAdminId(tenantId)
                .build();

        notification = notificationRepository.save(notification);
        return mapNotification(notification);
    }

    @Transactional
    public NotificationResponse markAsRead(String id, User user) {
        Long tenantId = getTenantId(user);
        Notification notification = notificationRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(notification.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
        notification.setIsRead(true);
        notification = notificationRepository.save(notification);
        return mapNotification(notification);
    }

    @Transactional
    public void markAllAsRead(User user) {
        Long tenantId = getTenantId(user);
        List<Notification> all = tenantId != null
                ? notificationRepository.findAllBySuperAdminIdOrderByCreatedAtDesc(tenantId)
                : notificationRepository.findAll();
        all.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(all);
    }

    @Transactional
    public void markMultipleAsRead(MarkReadRequest request, User user) {
        Long tenantId = getTenantId(user);
        if (request.getNotificationIds() == null) return;

        for (String idStr : request.getNotificationIds()) {
            Long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                continue;
            }
            notificationRepository.findById(id).ifPresent(n -> {
                if (tenantId == null || tenantId.equals(n.getSuperAdminId())) {
                    n.setIsRead(true);
                    notificationRepository.save(n);
                }
            });
        }
    }

    @Transactional
    public void deleteNotification(String id, User user) {
        Long tenantId = getTenantId(user);
        Long notificationId = parseId(id);
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(notification.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
        notificationRepository.delete(notification);
    }

    // ==================== Room Status (Housekeeping Tasks) ====================

    @Transactional(readOnly = true)
    public List<RoomStatusResponse> getRooms(String propertyId, User user) {
        Long tenantId = getTenantId(user);
        List<HousekeepingTask> tasks;
        if (propertyId != null) {
            tasks = housekeepingTaskRepository.findByPropertyIdAndSuperAdminIdOrderByScheduledDateAsc(
                    parseId(propertyId), tenantId);
        } else if (tenantId != null) {
            tasks = housekeepingTaskRepository.findBySuperAdminId(tenantId);
        } else {
            tasks = housekeepingTaskRepository.findAll();
        }
        return tasks.stream().map(this::mapRoomStatus).collect(Collectors.toList());
    }

    @Transactional
    public RoomStatusResponse updateRoomStatus(String id, RoomStatusUpdateRequest request, User user) {
        Long tenantId = getTenantId(user);
        HousekeepingTask task = housekeepingTaskRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Room task with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(task.getSuperAdminId())) {
            throw new ResourceNotFoundException("Room task with ID " + id + " not found.");
        }

        if (request.getStatus() != null) {
            task.setStatus(HousekeepingTask.TaskStatus.valueOf(request.getStatus().toUpperCase()));
        }
        if (request.getNotes() != null) {
            task.setNotes(request.getNotes());
        }
        task = housekeepingTaskRepository.save(task);
        return mapRoomStatus(task);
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

    private Property findPropertyOrThrow(String propertyId, User user) {
        Long tenantId = getTenantId(user);
        Long id = parseId(propertyId);
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + propertyId + " not found."));
        if (tenantId != null && !tenantId.equals(property.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + propertyId + " not found.");
        }
        return property;
    }

    private Booking findBookingOrThrow(String id, User user) {
        Long tenantId = getTenantId(user);
        Booking booking = bookingRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Resource with ID " + id + " not found."));
        if (tenantId != null && !tenantId.equals(booking.getSuperAdminId())) {
            throw new ResourceNotFoundException("Resource with ID " + id + " not found.");
        }
        return booking;
    }

    private AppSettings getActiveSettings(User user) {
        Long tenantId = getTenantId(user);
        if (tenantId == null) return null;
        return appSettingsRepository.findBySuperAdminId(tenantId).orElse(null);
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

    private User resolveGuestUser(BookingResponse request, User user) {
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

        Long tenantId = getTenantId(user);
        User newUser = User.builder()
                .name(request.getGuestName() != null ? request.getGuestName() : "Guest")
                .email(placeholderEmail)
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .phone(request.getGuestPhone())
                .role(Role.CUSTOMER)
                .superAdminId(tenantId)
                .isActive(true)
                .build();

        return userRepository.save(newUser);
    }

    // ==================== Concierge Management ====================

    private ConciergeAdminResponse toConciergeAdminResponse(ConciergeRequest c) {
        return ConciergeAdminResponse.builder()
                .id(String.valueOf(c.getId()))
                .userId(String.valueOf(c.getUser().getId()))
                .userName(c.getUser().getName() != null ? c.getUser().getName() : "")
                .userEmail(c.getUser().getEmail() != null ? c.getUser().getEmail() : "")
                .userPhone(c.getUser().getPhone() != null ? c.getUser().getPhone() : "")
                .bookingId(c.getBooking() != null ? String.valueOf(c.getBooking().getId()) : null)
                .bookingRef(c.getBooking() != null ? c.getBooking().getProperty().getName() : null)
                .requestType(c.getRequestType().name())
                .description(c.getDescription())
                .status(c.getStatus().name())
                .preferredDateTime(c.getPreferredDateTime() != null ? c.getPreferredDateTime().format(ISO_FMT) : null)
                .assignedStaffId(c.getAssignedStaff() != null ? String.valueOf(c.getAssignedStaff().getId()) : null)
                .assignedStaffName(c.getAssignedStaff() != null ? c.getAssignedStaff().getName() : null)
                .staffNotes(c.getStaffNotes())
                .createdAt(c.getCreatedAt() != null ? c.getCreatedAt().format(ISO_FMT) : null)
                .updatedAt(c.getUpdatedAt() != null ? c.getUpdatedAt().format(ISO_FMT) : null)
                .build();
    }

    @Transactional(readOnly = true)
    public List<ConciergeAdminResponse> listConciergeRequests(User user, String status, String type) {
        Long tenantId = getTenantId(user);
        List<ConciergeRequest> requests;

        if (status != null && !status.isBlank()) {
            ConciergeRequest.RequestStatus filterStatus;
            try {
                filterStatus = ConciergeRequest.RequestStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid status filter: " + status);
            }
            requests = conciergeRequestRepository.findByStatusAndSuperAdminId(filterStatus, tenantId);
        } else {
            requests = conciergeRequestRepository.findAllBySuperAdminId(tenantId);
        }

        if (type != null && !type.isBlank()) {
            requests = requests.stream()
                    .filter(r -> r.getRequestType().name().equalsIgnoreCase(type))
                    .collect(Collectors.toList());
        }

        return requests.stream()
                .map(this::toConciergeAdminResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ConciergeAdminResponse updateConciergeStatus(User user, String id, ConciergeStatusUpdateRequest request) {
        Long tenantId = getTenantId(user);
        ConciergeRequest concierge = conciergeRequestRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Concierge request with ID " + id + " not found."));

        if (!concierge.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Concierge request with ID " + id + " not found.");
        }

        ConciergeRequest.RequestStatus newStatus;
        try {
            newStatus = ConciergeRequest.RequestStatus.valueOf(request.getStatus().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid status: " + request.getStatus());
        }

        concierge.setStatus(newStatus);
        concierge = conciergeRequestRepository.save(concierge);

        createConciergeNotification(concierge, newStatus, user);

        return toConciergeAdminResponse(concierge);
    }

    @Transactional
    public ConciergeAdminResponse assignConciergeStaff(User user, String id, ConciergeAssignRequest request) {
        Long tenantId = getTenantId(user);
        ConciergeRequest concierge = conciergeRequestRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Concierge request with ID " + id + " not found."));

        if (!concierge.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Concierge request with ID " + id + " not found.");
        }

        User staff = userRepository.findById(request.getStaffId())
                .orElseThrow(() -> new ResourceNotFoundException("Staff with ID " + request.getStaffId() + " not found."));

        if (!staff.getSuperAdminId().equals(tenantId)) {
            throw new BadRequestException("Staff does not belong to your organization.");
        }

        concierge.setAssignedStaff(staff);
        if (concierge.getStatus() == ConciergeRequest.RequestStatus.PENDING) {
            concierge.setStatus(ConciergeRequest.RequestStatus.IN_PROGRESS);
        }
        concierge = conciergeRequestRepository.save(concierge);

        createNotification(
                "New Concierge Assignment",
                "You have been assigned to handle: " + concierge.getDescription(),
                Notification.NotificationType.INFO,
                "concierge",
                concierge.getId(),
                staff,
                tenantId);

        return toConciergeAdminResponse(concierge);
    }

    @Transactional
    public ConciergeAdminResponse updateConciergeNotes(User user, String id, ConciergeNotesRequest request) {
        Long tenantId = getTenantId(user);
        ConciergeRequest concierge = conciergeRequestRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Concierge request with ID " + id + " not found."));

        if (!concierge.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Concierge request with ID " + id + " not found.");
        }

        concierge.setStaffNotes(request.getNotes());
        concierge = conciergeRequestRepository.save(concierge);

        return toConciergeAdminResponse(concierge);
    }

    @Transactional(readOnly = true)
    public List<User> listStaffUsers(User user) {
        Long tenantId = getTenantId(user);
        return userRepository.findByRoleAndSuperAdminId(Role.STAFF, tenantId);
    }

    private void createConciergeNotification(ConciergeRequest concierge, ConciergeRequest.RequestStatus newStatus, User admin) {
        String title;
        String message;
        switch (newStatus) {
            case IN_PROGRESS:
                title = "Concierge Request In Progress";
                message = "Your " + concierge.getRequestType().name().toLowerCase().replace('_', ' ')
                        + " request is being processed: " + concierge.getDescription();
                break;
            case COMPLETED:
                title = "Concierge Request Completed";
                message = "Your " + concierge.getRequestType().name().toLowerCase().replace('_', ' ')
                        + " request has been completed: " + concierge.getDescription();
                break;
            case CANCELLED:
                title = "Concierge Request Cancelled";
                message = "Your " + concierge.getRequestType().name().toLowerCase().replace('_', ' ')
                        + " request has been cancelled: " + concierge.getDescription();
                break;
            default:
                return;
        }

        createNotification(title, message, Notification.NotificationType.INFO,
                "concierge", concierge.getId(), concierge.getUser(), getTenantId(admin));
    }

    private void createNotification(String title, String message, Notification.NotificationType type,
                                     String referenceType, Long referenceId, User user, Long tenantId) {
        Notification notification = Notification.builder()
                .user(user)
                .title(title)
                .message(message)
                .type(type)
                .isRead(false)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .superAdminId(tenantId)
                .build();
        notificationRepository.save(notification);
    }

    private User resolveSystemUser(User user) {
        if (user != null) return user;
        Long tenantId = getTenantId(user);
        if (tenantId != null) {
            List<User> superAdmins = userRepository.findByRoleAndSuperAdminId(Role.SUPER_ADMIN, tenantId);
            if (!superAdmins.isEmpty()) return superAdmins.get(0);
        }
        List<User> admins = userRepository.findByRoleAndSuperAdminId(Role.ADMIN, tenantId);
        if (!admins.isEmpty()) return admins.get(0);
        throw new IllegalStateException("No SUPER_ADMIN or ADMIN user found to associate system notifications with.");
    }

    private void createSystemNotification(String title, String message, Notification.NotificationType type,
                                           String referenceType, Long referenceId, User user) {
        Notification notification = Notification.builder()
                .user(resolveSystemUser(user))
                .title(title)
                .message(message)
                .type(type)
                .isRead(false)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .superAdminId(getTenantId(user))
                .build();

        notificationRepository.save(notification);
    }

    // ==================== Helpers: JSON parsing ====================

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseAmenities(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<String> parseRules(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<String> galleryImages(Property property) {
        List<PropertyImage> images = property.getImages();
        if (images == null) return Collections.emptyList();
        return images.stream()
                .filter(img -> !Boolean.TRUE.equals(img.getIsPrimary()))
                .sorted(Comparator.comparing(img -> img.getSortOrder() != null ? img.getSortOrder() : 0))
                .map(PropertyImage::getImageUrl)
                .collect(Collectors.toList());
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
                .description(property.getDescription())
                .location(property.getLocation())
                .state(property.getState())
                .city(property.getCity())
                .basePriceWeekday(property.getBasePriceWeekday())
                .basePriceWeekend(property.getBasePriceWeekend())
                .extraGuestCharge(property.getExtraGuestCharge())
                .cleaningFee(property.getCleaningFee())
                .image(image)
                .gallery(galleryImages(property))
                .amenities(parseAmenities(property.getAmenities()))
                .rules(parseRules(property.getHouseRules()))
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

    private RoomStatusResponse mapRoomStatus(HousekeepingTask task) {
        Property property = task.getProperty();
        return RoomStatusResponse.builder()
                .id(String.valueOf(task.getId()))
                .name(property != null ? property.getName() + " - " + task.getTaskType().name() : "Task " + task.getId())
                .status(task.getStatus() != null ? task.getStatus().name() : null)
                .assignedStaff(task.getAssignedTo() != null ? task.getAssignedTo().getName() : null)
                .notes(task.getNotes())
                .lastUpdated(task.getUpdatedAt() != null ? task.getUpdatedAt().format(ISO_FMT) : null)
                .build();
    }
}
