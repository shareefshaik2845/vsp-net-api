package com.vspnest.superadmin;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vspnest.approval.ApprovalRequest;
import com.vspnest.approval.ApprovalRequestRepository;
import com.vspnest.audit.AuditLog;
import com.vspnest.audit.AuditLogRepository;
import com.vspnest.booking.Booking;
import com.vspnest.booking.BookingRepository;
import com.vspnest.booking.CalendarBlockRepository;
import com.vspnest.common.exception.BadRequestException;
import com.vspnest.common.exception.ResourceNotFoundException;
import com.vspnest.concierge.ConciergeRequestRepository;
import com.vspnest.coupon.CouponRepository;
import com.vspnest.housekeeping.HousekeepingTaskRepository;
import com.vspnest.notification.Notification;
import com.vspnest.notification.NotificationRepository;
import com.vspnest.ota.OTAConfigRepository;
import com.vspnest.payment.InvoiceRepository;
import com.vspnest.payment.PaymentRepository;
import com.vspnest.payment.RefundRepository;
import com.vspnest.pricing.PricingRuleRepository;
import com.vspnest.property.FavoriteRepository;
import com.vspnest.property.Property;
import com.vspnest.property.PropertyImage;
import com.vspnest.property.PropertyRepository;
import com.vspnest.roster.RosterRepository;
import com.vspnest.rbac.RoleDefinition;
import com.vspnest.rbac.RoleDefinitionRepository;
import com.vspnest.rbac.RolePermission;
import com.vspnest.settings.AppSettings;
import com.vspnest.settings.AppSettingsRepository;
import com.vspnest.storage.FileStorageService;
import com.vspnest.superadmin.dto.*;
import com.vspnest.user.Role;
import com.vspnest.user.User;
import com.vspnest.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SuperAdminService {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    private static final Set<String> SYSTEM_ROLE_IDS = Set.of(
            "SUPER_ADMIN", "ADMIN", "STAFF", "ACCOUNTANT", "CUSTOMER"
    );
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final ApprovalRequestRepository approvalRequestRepository;
    private final RoleDefinitionRepository roleDefinitionRepository;
    private final AuditLogRepository auditLogRepository;
    private final AppSettingsRepository appSettingsRepository;

    private final BookingRepository bookingRepository;
    private final CalendarBlockRepository calendarBlockRepository;
    private final CouponRepository couponRepository;
    private final PricingRuleRepository pricingRuleRepository;
    private final OTAConfigRepository otaConfigRepository;
    private final HousekeepingTaskRepository housekeepingTaskRepository;
    private final NotificationRepository notificationRepository;
    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final RefundRepository refundRepository;
    private final ConciergeRequestRepository conciergeRequestRepository;
    private final RosterRepository rosterRepository;
    private final FavoriteRepository favoriteRepository;

    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final Set<String> KNOWN_SOURCES = Set.of("direct", "airbnb", "bookingCom", "agoda", "makemytrip", "goibibo");

    // ==================== Analytics ====================

    public AnalyticsResponse getRevenueSummary(User user) {
        Long tenantId = getTenantId(user);
        long totalBookings = bookingRepository.countBySuperAdminId(tenantId);
        List<Booking> allBookings = bookingRepository.findByStatusAndSuperAdminId(Booking.BookingStatus.CONFIRMED, tenantId);

        BigDecimal totalRevenue = allBookings.stream()
                .map(b -> b.getTotalAmount() != null ? b.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalNights = allBookings.stream()
                .filter(b -> b.getCheckInDate() != null && b.getCheckOutDate() != null)
                .mapToLong(b -> b.getCheckOutDate().toEpochDay() - b.getCheckInDate().toEpochDay())
                .sum();

        BigDecimal averageDailyRate = totalNights > 0
                ? totalRevenue.divide(BigDecimal.valueOf(totalNights), BigDecimal.ROUND_HALF_UP)
                : BigDecimal.ZERO;

        long pendingCount = bookingRepository.countByStatusAndSuperAdminId(Booking.BookingStatus.PENDING, tenantId);
        List<Booking> pendingBookings = bookingRepository.findByStatusAndSuperAdminId(Booking.BookingStatus.PENDING, tenantId);
        BigDecimal pendingBalance = pendingBookings.stream()
                .map(b -> b.getTotalAmount() != null ? b.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return AnalyticsResponse.builder()
                .totalRevenue(totalRevenue)
                .averageDailyRate(averageDailyRate)
                .totalNights((int) totalNights)
                .pendingBalance(pendingBalance)
                .currency("INR")
                .period(new AnalyticsResponse.PeriodInfo("2026-01-01", "2026-12-31"))
                .build();
    }

    public List<BookingSourceResponse> getBookingSources(User user) {
        Long tenantId = getTenantId(user);
        List<Booking> tenantBookings = bookingRepository.findBySuperAdminId(tenantId);

        long totalCount = tenantBookings.size();
        Map<String, List<Booking>> grouped = tenantBookings.stream()
                .collect(Collectors.groupingBy(
                        b -> b.getOtaPlatform() != null && !b.getOtaPlatform().isBlank()
                                ? b.getOtaPlatform().toLowerCase() : "direct"));

        List<BookingSourceResponse> sources = new ArrayList<>();
        for (String source : KNOWN_SOURCES) {
            List<Booking> group = grouped.getOrDefault(source, Collections.emptyList());
            int count = group.size();
            BigDecimal revenue = group.stream()
                    .map(b -> b.getTotalAmount() != null ? b.getTotalAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            double percentage = totalCount > 0 ? (count * 100.0 / totalCount) : 0.0;
            String label = getSourceLabel(source);
            sources.add(BookingSourceResponse.builder()
                    .source(source).label(label).count(count).revenue(revenue).percentage(percentage)
                    .build());
        }

        return sources;
    }

    public List<PropertyRevenueResponse> getResortRevenueTable(User user) {
        Long tenantId = getTenantId(user);
        List<Property> properties = propertyRepository.findByIsActiveTrueAndSuperAdminId(tenantId);

        return properties.stream().map(p -> {
            List<Booking> propBookings = bookingRepository.findBySuperAdminIdAndPropertyId(tenantId, p.getId());
            int totalBookings = propBookings.size();
            BigDecimal totalRevenue = propBookings.stream()
                    .map(b -> b.getTotalAmount() != null ? b.getTotalAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            long totalNights = propBookings.stream()
                    .filter(b -> b.getCheckInDate() != null && b.getCheckOutDate() != null)
                    .mapToLong(b -> b.getCheckOutDate().toEpochDay() - b.getCheckInDate().toEpochDay())
                    .sum();
            BigDecimal adr = totalNights > 0
                    ? totalRevenue.divide(BigDecimal.valueOf(totalNights), BigDecimal.ROUND_HALF_UP)
                    : BigDecimal.ZERO;
            double occupancy = p.getMaxGuests() != null && p.getMaxGuests() > 0 && totalNights > 0
                    ? Math.min(100.0, (totalNights * 100.0) / 365.0) : 0.0;

            return PropertyRevenueResponse.builder()
                    .propertyId(String.valueOf(p.getId()))
                    .propertyName(p.getName())
                    .totalBookings(totalBookings)
                    .totalRevenue(totalRevenue)
                    .occupancyRate(occupancy)
                    .averageDailyRate(adr)
                    .build();
        }).collect(Collectors.toList());
    }

    private String getSourceLabel(String source) {
        switch (source) {
            case "direct": return "Direct";
            case "airbnb": return "Airbnb";
            case "bookingCom": return "Booking.com";
            case "agoda": return "Agoda";
            case "makemytrip": return "MakeMyTrip";
            case "goibibo": return "Goibibo";
            default: return source;
        }
    }

    // ==================== Settings ====================

    public GlobalSettings getSettings(User user) {
        Long tenantId = getTenantId(user);
        AppSettings settings = appSettingsRepository.findBySuperAdminId(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "AppSettings for tenant " + tenantId + " not found."));
        return toGlobalSettings(settings);
    }

    @Transactional
    public GlobalSettings updateSettings(User user, GlobalSettingsUpdateRequest request) {
        Long tenantId = getTenantId(user);
        AppSettings settings = appSettingsRepository.findBySuperAdminId(tenantId)
                .orElseGet(() -> {
                    AppSettings defaults = AppSettings.builder()
                            .id(tenantId.intValue())
                            .taxRate(BigDecimal.valueOf(18.0))
                            .depositRate(BigDecimal.valueOf(10.0))
                            .multiPropertyEnabled(false)
                            .defaultCurrency("INR")
                            .timezone("Asia/Kolkata")
                            .freeCancellationDays(3)
                            .penaltyPercentAfter(50)
                            .noShowPenaltyPercent(100)
                            .superAdminId(tenantId)
                            .build();
                    return appSettingsRepository.save(defaults);
                });

        if (request.getTaxRate() != null) settings.setTaxRate(BigDecimal.valueOf(request.getTaxRate()));
        if (request.getDepositRate() != null) settings.setDepositRate(BigDecimal.valueOf(request.getDepositRate()));
        if (request.getMultiPropertyEnabled() != null) settings.setMultiPropertyEnabled(request.getMultiPropertyEnabled());
        if (request.getCancellationPolicy() != null) {
            GlobalSettings.CancellationPolicy policy = request.getCancellationPolicy();
            if (policy.getFreeCancellationDays() != null) settings.setFreeCancellationDays(policy.getFreeCancellationDays());
            if (policy.getPenaltyPercentAfter() != null) settings.setPenaltyPercentAfter(policy.getPenaltyPercentAfter());
            if (policy.getNoShowPenaltyPercent() != null) settings.setNoShowPenaltyPercent(policy.getNoShowPenaltyPercent());
        }

        settings = appSettingsRepository.save(settings);
        return toGlobalSettings(settings);
    }

    private GlobalSettings toGlobalSettings(AppSettings settings) {
        return GlobalSettings.builder()
                .taxRate(settings.getTaxRate() != null ? settings.getTaxRate().intValue() : null)
                .depositRate(settings.getDepositRate() != null ? settings.getDepositRate().intValue() : null)
                .multiPropertyEnabled(settings.getMultiPropertyEnabled())
                .defaultCurrency(settings.getDefaultCurrency())
                .timezone(settings.getTimezone())
                .cancellationPolicy(GlobalSettings.CancellationPolicy.builder()
                        .freeCancellationDays(settings.getFreeCancellationDays())
                        .penaltyPercentAfter(settings.getPenaltyPercentAfter())
                        .noShowPenaltyPercent(settings.getNoShowPenaltyPercent())
                        .build())
                .build();
    }

    // ==================== System ====================

    @Transactional
    public void factoryReset(User user) {
        Long tenantId = getTenantId(user);

        propertyRepository.findBySuperAdminId(tenantId).forEach(p -> {
            if (p.getImages() != null) {
                p.getImages().forEach(img -> fileStorageService.delete(img.getImageUrl()));
            }
        });

        favoriteRepository.deleteAll();
        conciergeRequestRepository.deleteAll();
        rosterRepository.deleteAll();
        notificationRepository.deleteAll();
        paymentRepository.deleteAll();
        invoiceRepository.deleteAll();
        refundRepository.deleteAll();
        bookingRepository.findBySuperAdminId(tenantId).forEach(b -> bookingRepository.delete(b));
        calendarBlockRepository.deleteAll();
        couponRepository.findBySuperAdminId(tenantId).forEach(c -> couponRepository.delete(c));
        pricingRuleRepository.deleteAll();
        otaConfigRepository.deleteAll();
        approvalRequestRepository.findBySuperAdminId(tenantId).forEach(a -> approvalRequestRepository.delete(a));
        auditLogRepository.deleteAll();
        housekeepingTaskRepository.deleteAll();
        propertyRepository.findBySuperAdminId(tenantId).forEach(p -> propertyRepository.delete(p));
        roleDefinitionRepository.findAllBySuperAdminId(tenantId).forEach(r -> roleDefinitionRepository.delete(r));
        appSettingsRepository.findBySuperAdminId(tenantId).ifPresent(s -> appSettingsRepository.delete(s));

        List<User> tenantUsers = userRepository.findBySuperAdminId(tenantId);
        tenantUsers.forEach(u -> {
            if (u.getRole() != Role.SUPER_ADMIN) {
                userRepository.delete(u);
            }
        });
    }

    public SchemaResponse getSchema(User user) {
        Long tenantId = getTenantId(user);

        List<RoleDefinition> tenantRoles = roleDefinitionRepository.findAllBySuperAdminId(tenantId);
        int rolePermissionsCount = tenantRoles.stream()
                .mapToInt(r -> r.getPermissions() != null ? r.getPermissions().size() : 0)
                .sum();

        List<SchemaResponse.TableInfo> tables = Arrays.asList(
                table("users", (int) userRepository.countBySuperAdminId(tenantId),
                        "id", "name", "email", "password_hash", "role", "status", "created_at", "last_login_at"),
                table("properties", (int) propertyRepository.findByIsActiveTrueAndSuperAdminId(tenantId).size(),
                        "id", "name", "tagline", "description", "location", "base_price_weekday", "base_price_weekend", "state", "city", "created_at"),
                table("bookings", (int) bookingRepository.countBySuperAdminId(tenantId),
                        "id", "property_id", "guest_name", "guest_email", "start_date", "end_date", "status", "total_amount", "created_at"),
                table("calendar_blocks", (int) calendarBlockRepository.countBySuperAdminId(tenantId),
                        "id", "property_id", "start_date", "end_date", "reason", "notes", "blocked_by"),
                table("coupons", (int) couponRepository.countBySuperAdminId(tenantId),
                        "id", "code", "type", "value", "expiry_date", "usage_limit", "usage_count", "is_active"),
                table("pricing_rules", (int) pricingRuleRepository.countBySuperAdminId(tenantId),
                        "id", "property_id", "name", "start_date", "end_date", "weekday_price", "weekend_price", "multiplier", "is_active"),
                table("ota_channels", (int) otaConfigRepository.findBySuperAdminId(tenantId).size(),
                        "id", "channel_name", "last_sync_time", "status", "conflicts_count", "sync_enabled"),
                table("rooms", (int) housekeepingTaskRepository.countBySuperAdminId(tenantId),
                        "id", "property_id", "name", "housekeeping_status", "assigned_staff", "notes", "last_updated"),
                table("approval_requests", (int) approvalRequestRepository.countBySuperAdminId(tenantId),
                        "id", "resource_type", "resource_id", "action", "payload", "requested_by", "approved_by", "status", "created_at", "resolved_at"),
                table("audit_logs", (int) auditLogRepository.countBySuperAdminId(tenantId),
                        "id", "user_id", "action", "target_type", "target_id", "details", "timestamp"),
                table("role_definitions", tenantRoles.size(),
                        "id", "display_name", "description"),
                table("role_permissions", rolePermissionsCount,
                        "id", "role_id", "resource", "actions")
        );
        return SchemaResponse.builder().tables(tables).build();
    }

    private static SchemaResponse.TableInfo table(String name, int rowCount, String... columns) {
        return SchemaResponse.TableInfo.builder()
                .name(name)
                .rowCount(rowCount)
                .columns(Arrays.asList(columns))
                .build();
    }

    // ==================== Properties - Image Upload ====================

    public ImageUploadResponse uploadImage(User user, MultipartFile file) {
        String url = fileStorageService.store(file, "temp");
        return ImageUploadResponse.builder()
                .url(url)
                .filename(file.getOriginalFilename())
                .size(file.getSize())
                .mimeType(file.getContentType())
                .build();
    }

    public List<ImageUploadResponse> uploadGallery(User user, MultipartFile[] files) {
        List<ImageUploadResponse> result = new ArrayList<>();
        for (MultipartFile file : files) {
            String url = fileStorageService.store(file, "temp");
            result.add(ImageUploadResponse.builder()
                    .url(url)
                    .filename(file.getOriginalFilename())
                    .size(file.getSize())
                    .mimeType(file.getContentType())
                    .build());
        }
        return result;
    }

    // ==================== Properties CRUD ====================

    public List<PropertyResponse> getProperties(User user) {
        Long tenantId = getTenantId(user);
        return propertyRepository.findByIsActiveTrueAndSuperAdminId(tenantId).stream()
                .map(this::toPropertyResponse)
                .collect(Collectors.toList());
    }

    public PropertyResponse getProperty(User user, String id) {
        Long tenantId = getTenantId(user);
        Property property = propertyRepository.findById(parseLongId(id, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property", "id", id));
        if (!property.getSuperAdminId().equals(tenantId)) {
            throw new AccessDeniedException("Property does not belong to this tenant");
        }
        return toPropertyResponse(property);
    }

    @Transactional
    public PropertyResponse createProperty(User user, String name, String tagline, String description, String location,
                                           String state, String city, BigDecimal basePriceWeekday,
                                           BigDecimal basePriceWeekend, BigDecimal extraGuestCharge,
                                           BigDecimal cleaningFee, MultipartFile image, MultipartFile[] gallery,
                                           String amenitiesJson, String rulesJson) {

        List<AmenityItem> amenityList = parseAmenities(amenitiesJson);
        List<String> rulesList = parseRules(rulesJson);

        Long tenantId = getTenantId(user);
        Property property = Property.builder()
                .name(name)
                .tagline(tagline)
                .description(description)
                .location(location)
                .state(state)
                .city(city)
                .propertyType(Property.PropertyType.VILLA)
                .pricePerNight(basePriceWeekday != null ? basePriceWeekday : BigDecimal.ZERO)
                .basePriceWeekday(basePriceWeekday)
                .basePriceWeekend(basePriceWeekend)
                .extraGuestCharge(extraGuestCharge != null ? extraGuestCharge : BigDecimal.ZERO)
                .cleaningFee(cleaningFee != null ? cleaningFee : BigDecimal.ZERO)
                .maxGuests(2)
                .bedrooms(1)
                .bathrooms(1)
                .superAdminId(tenantId)
                .isActive(true)
                .isAvailable(true)
                .amenities(writeAmenities(amenityList))
                .houseRules(writeRules(rulesList))
                .build();

        property = propertyRepository.save(property);

        String subdir = "properties/" + property.getId();
        List<PropertyImage> images = new ArrayList<>();
        if (image != null && !image.isEmpty()) {
            String url = fileStorageService.store(image, subdir);
            images.add(PropertyImage.builder()
                    .property(property)
                    .imageUrl(url)
                    .isPrimary(true)
                    .sortOrder(0)
                    .build());
        }

        if (gallery != null) {
            int sortOrder = 1;
            for (MultipartFile file : gallery) {
                if (file != null && !file.isEmpty()) {
                    String url = fileStorageService.store(file, subdir);
                    images.add(PropertyImage.builder()
                            .property(property)
                            .imageUrl(url)
                            .isPrimary(false)
                            .sortOrder(sortOrder++)
                            .build());
                }
            }
        }

        property.setImages(images);
        property = propertyRepository.save(property);

        return toPropertyResponse(property);
    }

    @Transactional
    public PropertyResponse updateProperty(User user, String id, String name, String tagline, String description,
                                           String location, String state, String city,
                                           BigDecimal basePriceWeekday, BigDecimal basePriceWeekend,
                                           BigDecimal extraGuestCharge, BigDecimal cleaningFee,
                                           MultipartFile image, MultipartFile[] gallery,
                                           String amenitiesJson, String rulesJson,
                                           String galleryUrlsToRemoveJson) {

        Long tenantId = getTenantId(user);
        Property property = propertyRepository.findById(parseLongId(id, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property", "id", id));
        if (!property.getSuperAdminId().equals(tenantId)) {
            throw new AccessDeniedException("Property does not belong to this tenant");
        }

        if (name != null) property.setName(name);
        if (tagline != null) property.setTagline(tagline);
        if (description != null) property.setDescription(description);
        if (location != null) property.setLocation(location);
        if (state != null) property.setState(state);
        if (city != null) property.setCity(city);
        if (basePriceWeekday != null) property.setBasePriceWeekday(basePriceWeekday);
        if (basePriceWeekend != null) property.setBasePriceWeekend(basePriceWeekend);
        if (extraGuestCharge != null) property.setExtraGuestCharge(extraGuestCharge);
        if (cleaningFee != null) property.setCleaningFee(cleaningFee);

        List<PropertyImage> images = property.getImages() != null
                ? new ArrayList<>(property.getImages())
                : new ArrayList<>();

        String subdir = "properties/" + property.getId();

        if (image != null && !image.isEmpty()) {
            for (PropertyImage existing : images) {
                if (Boolean.TRUE.equals(existing.getIsPrimary())) {
                    fileStorageService.delete(existing.getImageUrl());
                }
            }
            images.removeIf(img -> Boolean.TRUE.equals(img.getIsPrimary()));
            String url = fileStorageService.store(image, subdir);
            images.add(PropertyImage.builder()
                    .property(property)
                    .imageUrl(url)
                    .isPrimary(true)
                    .sortOrder(0)
                    .build());
        }

        if (gallery != null) {
            int nextSortOrder = images.stream()
                    .mapToInt(img -> img.getSortOrder() != null ? img.getSortOrder() : 0)
                    .max()
                    .orElse(0) + 1;
            for (MultipartFile file : gallery) {
                if (file != null && !file.isEmpty()) {
                    String url = fileStorageService.store(file, subdir);
                    images.add(PropertyImage.builder()
                            .property(property)
                            .imageUrl(url)
                            .isPrimary(false)
                            .sortOrder(nextSortOrder++)
                            .build());
                }
            }
        }

        if (galleryUrlsToRemoveJson != null) {
            try {
                List<String> removeUrls = objectMapper.readValue(galleryUrlsToRemoveJson, new TypeReference<List<String>>() {});
                for (String removeUrl : removeUrls) {
                    fileStorageService.delete(removeUrl);
                }
                images.removeIf(img -> removeUrls.contains(img.getImageUrl()));
            } catch (Exception ignored) {
            }
        }

        property.setImages(images);

        if (amenitiesJson != null) {
            property.setAmenities(writeAmenities(parseAmenities(amenitiesJson)));
        }

        if (rulesJson != null) {
            property.setHouseRules(writeRules(parseRules(rulesJson)));
        }

        property = propertyRepository.save(property);
        return toPropertyResponse(property);
    }

    @Transactional
    public void deleteProperty(User user, String id) {
        Long tenantId = getTenantId(user);
        Long propertyId = parseLongId(id, "Property");
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Property", "id", id));
        if (!property.getSuperAdminId().equals(tenantId)) {
            throw new AccessDeniedException("Property does not belong to this tenant");
        }
        propertyRepository.deleteById(propertyId);
    }

    private PropertyResponse toPropertyResponse(Property property) {
        List<PropertyImage> images = property.getImages() != null ? property.getImages() : Collections.emptyList();

        String image = images.stream()
                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                .map(PropertyImage::getImageUrl)
                .findFirst()
                .orElse(null);

        List<String> gallery = images.stream()
                .filter(img -> !Boolean.TRUE.equals(img.getIsPrimary()))
                .sorted(Comparator.comparing(img -> img.getSortOrder() != null ? img.getSortOrder() : 0))
                .map(PropertyImage::getImageUrl)
                .collect(Collectors.toList());

        return PropertyResponse.builder()
                .id(String.valueOf(property.getId()))
                .name(property.getName())
                .tagline(property.getTagline())
                .description(property.getDescription())
                .location(property.getLocation())
                .basePriceWeekday(property.getBasePriceWeekday())
                .basePriceWeekend(property.getBasePriceWeekend())
                .extraGuestCharge(property.getExtraGuestCharge())
                .cleaningFee(property.getCleaningFee())
                .state(property.getState())
                .city(property.getCity())
                .image(image)
                .gallery(gallery)
                .amenities(parseAmenities(property.getAmenities()))
                .rules(parseRules(property.getHouseRules()))
                .createdAt(toIso(property.getCreatedAt()))
                .updatedAt(toIso(property.getUpdatedAt()))
                .isActive(property.getIsActive())
                .build();
    }

    private List<AmenityItem> parseAmenities(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<List<AmenityItem>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String writeAmenities(List<AmenityItem> amenities) {
        try {
            return objectMapper.writeValueAsString(amenities != null ? amenities : Collections.emptyList());
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> parseRules(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String writeRules(List<String> rules) {
        try {
            return objectMapper.writeValueAsString(rules != null ? rules : Collections.emptyList());
        } catch (Exception e) {
            return "[]";
        }
    }

    // ==================== Users ====================

    public Map<String, Object> getUsers(User user, String role, String status, String search, int page, int pageSize) {
        Long tenantId = getTenantId(user);
        Role roleEnum = role != null ? apiStringToRole(role) : null;
        String searchPattern = (search != null && !search.isEmpty()) ? "%" + search.toLowerCase() + "%" : null;

        Pageable pageable = PageRequest.of(page - 1, pageSize);
        Page<User> usersPage = userRepository.searchUsers(searchPattern, roleEnum, tenantId, pageable);

        List<UserResponse> users = usersPage.getContent().stream()
                .map(this::toUserResponse)
                .filter(u -> status == null || status.equals(u.getStatus()))
                .collect(Collectors.toList());

        PaginationInfo pagination = PaginationInfo.builder()
                .total((int) usersPage.getTotalElements())
                .page(page)
                .pageSize(pageSize)
                .totalPages(usersPage.getTotalPages())
                .build();

        Map<String, Object> result = new HashMap<>();
        result.put("users", users);
        result.put("pagination", pagination);
        return result;
    }

    @Transactional
    public Map<String, Object> createUser(User user, String name, String email, String password, String phone,
                                          String role, String status) {
        if (password == null || password.length() < 6) {
            throw new BadRequestException("Password must be at least 6 characters.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("A user with this email already exists.");
        }

        Role roleEnum = apiStringToRole(role);

        Long tenantId = getTenantId(user);
        User newUser = User.builder()
                .name(name)
                .email(email)
                .password(passwordEncoder.encode(password))
                .phone(phone)
                .role(roleEnum)
                .superAdminId(tenantId)
                .isActive(true)
                .build();

        newUser = userRepository.save(newUser);

        if ("inactive".equals(status)) {
            newUser.setActive(false);
            newUser = userRepository.save(newUser);
        }

        UserResponse userResponse = toUserResponse(newUser);

        Map<String, Object> result = new HashMap<>();
        result.put("user", userResponse);
        result.put("roleLabel", userResponse.getRoleLabel());
        return result;
    }

    public Map<String, Object> getUser(User user, String id) {
        Long tenantId = getTenantId(user);
        Long userId = parseLongId(id, "User");
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        boolean belongsToTenant = targetUser.getSuperAdminId() != null
                ? targetUser.getSuperAdminId().equals(tenantId)
                : targetUser.getId().equals(tenantId);
        if (!belongsToTenant) {
            throw new AccessDeniedException("User does not belong to this tenant");
        }

        UserResponse detail = toUserResponse(targetUser);
        detail.setAuditLog(auditLogRepository.findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(userId, tenantId).stream()
                .map(log -> UserAuditEntry.builder()
                        .action(log.getAction())
                        .target(log.getEntityType())
                        .timestamp(toIso(log.getCreatedAt()))
                        .build())
                .collect(Collectors.toList()));

        Map<String, Object> result = new HashMap<>();
        result.put("user", detail);
        return result;
    }

    @Transactional
    public Map<String, Object> updateUser(User user, String id, String name, String phone, String status, String role) {
        Long tenantId = getTenantId(user);
        Long userId = parseLongId(id, "User");
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        boolean belongsToTenant = targetUser.getSuperAdminId() != null
                ? targetUser.getSuperAdminId().equals(tenantId)
                : targetUser.getId().equals(tenantId);
        if (!belongsToTenant) {
            throw new AccessDeniedException("User does not belong to this tenant");
        }

        if (name != null) targetUser.setName(name);
        if (phone != null) targetUser.setPhone(phone);
        if (status != null) targetUser.setActive("active".equals(status));
        if (role != null) targetUser.setRole(apiStringToRole(role));

        targetUser = userRepository.save(targetUser);

        Map<String, Object> result = new HashMap<>();
        result.put("user", toUserResponse(targetUser));
        return result;
    }

    @Transactional
    public void deleteUser(User user, String id) {
        Long tenantId = getTenantId(user);
        Long userId = parseLongId(id, "User");
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        boolean belongsToTenant = targetUser.getSuperAdminId() != null
                ? targetUser.getSuperAdminId().equals(tenantId)
                : targetUser.getId().equals(tenantId);
        if (!belongsToTenant) {
            throw new AccessDeniedException("User does not belong to this tenant");
        }

        if (targetUser.getRole() == Role.SUPER_ADMIN) {
            long superAdminCount = userRepository.countByRoleAndSuperAdminId(Role.SUPER_ADMIN, tenantId);
            if (superAdminCount <= 1) {
                throw new BadRequestException("LAST_SUPER_ADMIN");
            }
        }

        targetUser.setActive(false);
        userRepository.save(targetUser);
    }

    private UserResponse toUserResponse(User user) {
        String roleStr = roleToApiString(user.getRole());
        return UserResponse.builder()
                .id(String.valueOf(user.getId()))
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(roleStr)
                .roleLabel(getRoleLabel(roleStr))
                .status(user.isActive() ? "active" : "inactive")
                .avatar(user.getProfileImageUrl())
                .createdAt(toIso(user.getCreatedAt()))
                .updatedAt(toIso(user.getUpdatedAt()))
                .lastLoginAt(null)
                .createdBy(null)
                .updatedBy(null)
                .build();
    }

    // ==================== Approvals ====================

    public List<ApprovalResponse> getApprovals(User user) {
        Long tenantId = getTenantId(user);
        return approvalRequestRepository.findBySuperAdminId(tenantId).stream()
                .map(this::toApprovalResponse)
                .collect(Collectors.toList());
    }

    public Map<String, Object> getPendingApprovals(User user) {
        Long tenantId = getTenantId(user);
        List<ApprovalResponse> pending = approvalRequestRepository.findByStatusAndSuperAdminId(
                        ApprovalRequest.ApprovalStatus.PENDING, tenantId).stream()
                .map(this::toApprovalResponse)
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("approvals", pending);
        result.put("totalPending", pending.size());
        return result;
    }

    @Transactional
    public Map<String, Object> resolveApproval(User user, String id, ApprovalResolveRequest request) {
        Long tenantId = getTenantId(user);
        Long approvalId = parseLongId(id, "ApprovalRequest");
        ApprovalRequest approval = approvalRequestRepository.findById(approvalId)
                .orElseThrow(() -> new ResourceNotFoundException("ApprovalRequest", "id", id));

        if (!tenantId.equals(approval.getSuperAdminId())) {
            throw new AccessDeniedException("Approval request does not belong to this tenant");
        }

        ApprovalRequest.ApprovalStatus newStatus;
        try {
            newStatus = ApprovalRequest.ApprovalStatus.valueOf(request.getStatus().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            throw new BadRequestException("Invalid approval status: " + request.getStatus());
        }

        approval.setStatus(newStatus);
        approval.setResolvedAt(LocalDateTime.now());
        if (request.getRejectionReason() != null) {
            approval.setRejectionReason(request.getRejectionReason());
        }

        approval.setApprovedBy(user);

        approval = approvalRequestRepository.save(approval);

        Map<String, Object> payload = parsePayload(approval.getPayload());
        String resourceInfo = "";
        if (payload.containsKey("bookingId")) {
            resourceInfo = " for booking " + payload.get("bookingId");
        } else if (payload.containsKey("couponCode")) {
            resourceInfo = " for coupon " + payload.get("couponCode");
        }

        String message;
        if (newStatus == ApprovalRequest.ApprovalStatus.APPROVED) {
            message = "Approval request " + id + " has been approved." + resourceInfo;
            if (payload.containsKey("refundAmount")) {
                message = "Approval request " + id + " has been approved. Refund of INR " + payload.get("refundAmount") + resourceInfo + " will be processed.";
            }
        } else if (newStatus == ApprovalRequest.ApprovalStatus.REJECTED) {
            message = "Approval request " + id + " has been rejected.";
        } else {
            message = "Approval request " + id + " has been " + request.getStatus() + ".";
        }

        Map<String, Object> result = new HashMap<>();
        result.put("approval", toApprovalResponse(approval));
        result.put("message", message);
        return result;
    }

    private ApprovalResponse toApprovalResponse(ApprovalRequest approval) {
        return ApprovalResponse.builder()
                .id(String.valueOf(approval.getId()))
                .resourceType(approval.getResourceType())
                .resourceId(approval.getResourceId())
                .action(approval.getAction())
                .payload(parsePayload(approval.getPayload()))
                .requestedBy(approval.getRequestedBy() != null ? String.valueOf(approval.getRequestedBy().getId()) : null)
                .requestedByName(approval.getRequestedBy() != null ? approval.getRequestedBy().getName() : null)
                .approvedBy(approval.getApprovedBy() != null ? String.valueOf(approval.getApprovedBy().getId()) : null)
                .approvedByName(approval.getApprovedBy() != null ? approval.getApprovedBy().getName() : null)
                .status(approval.getStatus().name().toLowerCase(Locale.ROOT))
                .createdAt(toIso(approval.getCreatedAt()))
                .resolvedAt(toIso(approval.getResolvedAt()))
                .rejectionReason(approval.getRejectionReason())
                .build();
    }

    private Map<String, Object> parsePayload(String json) {
        if (json == null || json.isBlank()) return new HashMap<>();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    // ==================== Roles ====================

    public List<RoleResponse> getRoles(User user) {
        Long tenantId = getTenantId(user);
        return roleDefinitionRepository.findAll().stream()
                .filter(r -> tenantId.equals(r.getSuperAdminId()) || Boolean.TRUE.equals(r.getIsSystem()))
                .map(this::toRoleResponse)
                .collect(Collectors.toList());
    }

    public RoleResponse getRole(User user, String id) {
        RoleDefinition role = roleDefinitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", id));
        if (!Boolean.TRUE.equals(role.getIsSystem()) && !SYSTEM_ROLE_IDS.contains(role.getId()) && role.getSuperAdminId() != null) {
            Long tenantId = getTenantId(user);
            if (!tenantId.equals(role.getSuperAdminId())) {
                throw new AccessDeniedException("Role does not belong to this tenant");
            }
        }
        return toRoleResponse(role);
    }

    @Transactional
    public Map<String, Object> updateRole(User user, String id, RoleUpdateRequest request) {
        RoleDefinition role = roleDefinitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", id));

        boolean isSystem = Boolean.TRUE.equals(role.getIsSystem()) || SYSTEM_ROLE_IDS.contains(role.getId());

        if (!isSystem && role.getSuperAdminId() != null) {
            Long tenantId = getTenantId(user);
            if (!tenantId.equals(role.getSuperAdminId())) {
                throw new AccessDeniedException("Role does not belong to this tenant");
            }
        }

        if (isSystem && role.getSuperAdminId() != null) {
            role.setSuperAdminId(null);
        }

        String dn = request.getDisplayName();
        String desc = request.getDescription();
        boolean hasDn = dn != null && !dn.isBlank();
        boolean hasDesc = desc != null && !desc.isBlank();

        if (isSystem) {
            if (hasDn) {
                throw new BadRequestException("Cannot change display name of system role");
            }
            if (hasDesc) {
                throw new BadRequestException("Cannot change description of system role");
            }
        } else {
            if (hasDn) role.setDisplayName(dn);
            if (hasDesc) role.setDescription(desc);
        }

        if (request.getPermissions() != null) {
            role.getPermissions().clear();
            for (PermissionItem item : request.getPermissions()) {
                role.getPermissions().add(RolePermission.builder()
                        .role(role)
                        .resource(item.getResource())
                        .actions(actionsToString(item.getActions()))
                        .build());
            }
        }

        role = roleDefinitionRepository.save(role);

        Map<String, Object> result = new HashMap<>();
        result.put("role", toRoleResponse(role));
        return result;
    }

    private RoleResponse toRoleResponse(RoleDefinition role) {
        List<PermissionItem> permissions = role.getPermissions().stream()
                .map(p -> PermissionItem.builder()
                        .resource(p.getResource())
                        .actions(actionsToList(p.getActions()))
                        .build())
                .collect(Collectors.toList());

        return RoleResponse.builder()
                .id(role.getId())
                .displayName(role.getDisplayName())
                .description(role.getDescription())
                .isSystem(role.getIsSystem())
                .permissions(permissions)
                .build();
    }

    private List<String> actionsToList(String actions) {
        if (actions == null || actions.isBlank()) return new ArrayList<>();
        return Arrays.stream(actions.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    private String actionsToString(List<String> actions) {
        if (actions == null) return "";
        return String.join(",", actions);
    }

    // ==================== Audit Logs ====================

    public Map<String, Object> getAuditLogs(User user, String userId, String action, String from, String to,
                                            int page, int pageSize) {
        LocalDateTime fromDateTime = (from != null) ? LocalDate.parse(from).atStartOfDay() : null;
        LocalDateTime toDateTime = (to != null) ? LocalDate.parse(to).atTime(23, 59, 59) : null;
        Long userIdLong = userId != null ? parseLongId(userId, "User") : null;
        Long tenantId = getTenantId(user);

        Pageable pageable = PageRequest.of(page - 1, pageSize);
        long totalElements;
        int totalPages;
        List<AuditLogResponse> pageItems;

        if (fromDateTime != null && toDateTime != null && userIdLong != null && action != null) {
            Page<AuditLog> auditPage = auditLogRepository.findBySuperAdminIdAndUserIdAndActionAndCreatedAtBetweenOrderByCreatedAtDesc(
                    tenantId, userIdLong, action, fromDateTime, toDateTime, pageable);
            List<AuditLog> auditLogs = auditPage.getContent();
            Map<Long, User> userMap = buildUserMap(auditLogs);
            pageItems = auditLogs.stream()
                    .map(log -> toAuditLogResponse(log, userMap))
                    .collect(Collectors.toList());
            totalElements = auditPage.getTotalElements();
            totalPages = auditPage.getTotalPages();
        } else if (fromDateTime != null && toDateTime != null) {
            Page<AuditLog> auditPage = auditLogRepository.findBySuperAdminIdAndCreatedAtBetweenOrderByCreatedAtDesc(
                    tenantId, fromDateTime, toDateTime, pageable);
            List<AuditLog> auditLogs = auditPage.getContent();
            Map<Long, User> userMap = buildUserMap(auditLogs);
            pageItems = auditLogs.stream()
                    .map(log -> toAuditLogResponse(log, userMap))
                    .collect(Collectors.toList());
            totalElements = auditPage.getTotalElements();
            totalPages = auditPage.getTotalPages();
        } else {
            List<AuditLog> allLogs = auditLogRepository.findBySuperAdminId(tenantId, Pageable.unpaged()).getContent();
            List<AuditLog> filteredList = allLogs.stream()
                    .filter(log -> userIdLong == null || userIdLong.equals(log.getUserId()))
                    .filter(log -> action == null || action.equals(log.getAction()))
                    .filter(log -> fromDateTime == null || (log.getCreatedAt() != null && !log.getCreatedAt().isBefore(fromDateTime)))
                    .filter(log -> toDateTime == null || (log.getCreatedAt() != null && !log.getCreatedAt().isAfter(toDateTime)))
                    .sorted(Comparator.comparing(AuditLog::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                    .collect(Collectors.toList());
            Map<Long, User> userMap = buildUserMap(filteredList);
            List<AuditLogResponse> filtered = filteredList.stream()
                    .map(log -> toAuditLogResponse(log, userMap))
                    .collect(Collectors.toList());
            totalElements = filtered.size();
            totalPages = (int) Math.ceil((double) totalElements / pageSize);
            int fromIndex = (page - 1) * pageSize;
            int toIndex = Math.min(fromIndex + pageSize, (int) totalElements);
            pageItems = fromIndex >= totalElements ? Collections.emptyList() : filtered.subList(fromIndex, toIndex);
        }

        PaginationInfo pagination = PaginationInfo.builder()
                .total((int) totalElements)
                .page(page)
                .pageSize(pageSize)
                .totalPages(totalPages)
                .build();

        Map<String, Object> result = new HashMap<>();
        result.put("logs", pageItems);
        result.put("pagination", pagination);
        return result;
    }

    private Map<Long, User> buildUserMap(List<AuditLog> logs) {
        Set<Long> userIds = logs.stream()
                .map(AuditLog::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
    }

    private AuditLogResponse toAuditLogResponse(AuditLog log, Map<Long, User> userMap) {
        String userName = null;
        String userRole = null;
        if (log.getUserId() != null) {
            User user = userMap.get(log.getUserId());
            if (user != null) {
                userName = user.getName();
                userRole = roleToApiString(user.getRole());
            }
        }

        return AuditLogResponse.builder()
                .id(String.valueOf(log.getId()))
                .userId(log.getUserId() != null ? String.valueOf(log.getUserId()) : null)
                .userName(userName)
                .userRole(userRole)
                .action(log.getAction())
                .targetType(log.getEntityType())
                .targetId(log.getEntityId() != null ? String.valueOf(log.getEntityId()) : null)
                .details(log.getDetails())
                .timestamp(toIso(log.getCreatedAt()))
                .build();
    }

    // ==================== Helpers ====================

    private String getRoleLabel(String role) {
        if (role == null) return "";
        switch (role) {
            case "superAdmin": return "Super Administrator";
            case "admin": return "Administrator";
            case "staff": return "Staff";
            case "accountant": return "Accountant";
            case "customer": return "Customer Suite";
            default: return role;
        }
    }

    private String roleToApiString(Role role) {
        if (role == null) return null;
        switch (role) {
            case SUPER_ADMIN: return "superAdmin";
            case ADMIN: return "admin";
            case STAFF: return "staff";
            case ACCOUNTANT: return "accountant";
            case CUSTOMER: return "customer";
            default: return role.name();
        }
    }

    private Role apiStringToRole(String role) {
        if (role == null) return null;
        switch (role) {
            case "superAdmin": return Role.SUPER_ADMIN;
            case "admin": return Role.ADMIN;
            case "staff": return Role.STAFF;
            case "accountant": return Role.ACCOUNTANT;
            case "customer": return Role.CUSTOMER;
            default: throw new BadRequestException("Invalid role: " + role);
        }
    }

    private Long parseLongId(String id, String resourceName) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException e) {
            throw new ResourceNotFoundException(resourceName, "id", id);
        }
    }

    private String toIso(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.format(ISO_FMT);
    }

    private Long getTenantId(User user) {
        return user.getTenantId();
    }

    // ==================== Bookings (cross-property) ====================

    public List<Map<String, Object>> getAllBookings(User user) {
        Long tenantId = getTenantId(user);
        return bookingRepository.findBySuperAdminId(tenantId).stream()
                .map(b -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", String.valueOf(b.getId()));
                    map.put("propertyId", String.valueOf(b.getProperty().getId()));
                    map.put("propertyName", b.getProperty().getName());
                    map.put("guestName", b.getUser().getName());
                    map.put("guestEmail", b.getUser().getEmail());
                    map.put("guestPhone", b.getUser().getPhone());
                    map.put("otaPlatform", b.getOtaPlatform());
                    map.put("specialRequests", b.getSpecialRequests());
                    map.put("checkInDate", b.getCheckInDate() != null ? b.getCheckInDate().format(DATE_FMT) : null);
                    map.put("checkOutDate", b.getCheckOutDate() != null ? b.getCheckOutDate().format(DATE_FMT) : null);
                    map.put("guestsCount", b.getGuestsCount());
                    map.put("totalAmount", b.getTotalAmount());
                    map.put("status", b.getStatus().name());
                    map.put("discountAmount", b.getDiscountAmount());
                    map.put("createdAt", b.getCreatedAt() != null ? b.getCreatedAt().format(ISO_FMT) : null);
                    return map;
                })
                .collect(Collectors.toList());
    }

    // ==================== Notifications ====================

    public List<Map<String, Object>> getAllNotifications(User user) {
        Long tenantId = getTenantId(user);
        return notificationRepository.findAllBySuperAdminIdOrderByCreatedAtDesc(tenantId).stream()
                .map(this::toNotificationMap)
                .collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> createNotification(User user, String title, String message, String type,
                                                    String referenceType, String referenceId) {
        Long tenantId = getTenantId(user);

        Notification notification = Notification.builder()
                .user(user)
                .title(title)
                .message(message)
                .type(type != null ? Notification.NotificationType.valueOf(type.toUpperCase()) : Notification.NotificationType.SYSTEM)
                .isRead(false)
                .superAdminId(tenantId)
                .build();
        if (referenceId != null) {
            try {
                notification.setReferenceId(Long.parseLong(referenceId));
            } catch (NumberFormatException ignored) {}
        }
        notification.setReferenceType(referenceType);
        notification = notificationRepository.save(notification);
        return toNotificationMap(notification);
    }

    @Transactional
    public void markNotificationRead(User user, Long id) {
        Long tenantId = getTenantId(user);
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", String.valueOf(id)));
        if (!tenantId.equals(notification.getSuperAdminId())) {
            throw new AccessDeniedException("Notification does not belong to this tenant");
        }
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void deleteNotification(User user, Long id) {
        Long tenantId = getTenantId(user);
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", String.valueOf(id)));
        if (!tenantId.equals(notification.getSuperAdminId())) {
            throw new AccessDeniedException("Notification does not belong to this tenant");
        }
        notificationRepository.deleteById(id);
    }

    private Map<String, Object> toNotificationMap(Notification n) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", String.valueOf(n.getId()));
        map.put("title", n.getTitle());
        map.put("message", n.getMessage());
        map.put("type", n.getType().name().toLowerCase());
        map.put("isRead", n.getIsRead());
        map.put("referenceType", n.getReferenceType());
        map.put("referenceId", n.getReferenceId() != null ? String.valueOf(n.getReferenceId()) : null);
        map.put("createdAt", n.getCreatedAt() != null ? n.getCreatedAt().format(ISO_FMT) : null);
        return map;
    }
}