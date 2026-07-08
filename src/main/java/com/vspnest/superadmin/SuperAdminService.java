package com.vspnest.superadmin;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vspnest.approval.ApprovalRequest;
import com.vspnest.approval.ApprovalRequestRepository;
import com.vspnest.audit.AuditLog;
import com.vspnest.audit.AuditLogRepository;
import com.vspnest.booking.BookingRepository;
import com.vspnest.booking.CalendarBlockRepository;
import com.vspnest.common.exception.BadRequestException;
import com.vspnest.common.exception.ResourceNotFoundException;
import com.vspnest.coupon.CouponRepository;
import com.vspnest.housekeeping.HousekeepingTaskRepository;
import com.vspnest.notification.Notification;
import com.vspnest.notification.NotificationRepository;
import com.vspnest.ota.OTAConfigRepository;
import com.vspnest.pricing.PricingRuleRepository;
import com.vspnest.property.Property;
import com.vspnest.property.PropertyImage;
import com.vspnest.property.PropertyRepository;
import com.vspnest.rbac.RoleDefinition;
import com.vspnest.rbac.RoleDefinitionRepository;
import com.vspnest.rbac.RolePermission;
import com.vspnest.settings.AppSettings;
import com.vspnest.settings.AppSettingsRepository;
import com.vspnest.superadmin.dto.*;
import com.vspnest.user.Role;
import com.vspnest.user.User;
import com.vspnest.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * SuperAdminService — now backed by real Spring Data JPA repositories /
 * Postgres persistence instead of in-memory {@code ConcurrentHashMap}s.
 *
 * Seed data used to live in {@code @PostConstruct} methods here; it now lives
 * permanently in the Flyway migrations ({@code V1__init_schema.sql},
 * {@code V2__extend_schema_for_live_services.sql}) and in
 * {@code com.vspnest.config.DataSeeder}. This class only reads/writes rows.
 */
@Service
@RequiredArgsConstructor
public class SuperAdminService {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final Integer APP_SETTINGS_ID = 1;

    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final ApprovalRequestRepository approvalRequestRepository;
    private final RoleDefinitionRepository roleDefinitionRepository;
    private final AuditLogRepository auditLogRepository;
    private final AppSettingsRepository appSettingsRepository;

    // Only used for read-only row counts on the /system/schema endpoint.
    private final BookingRepository bookingRepository;
    private final CalendarBlockRepository calendarBlockRepository;
    private final CouponRepository couponRepository;
    private final PricingRuleRepository pricingRuleRepository;
    private final OTAConfigRepository otaConfigRepository;
    private final HousekeepingTaskRepository housekeepingTaskRepository;
    private final NotificationRepository notificationRepository;

    private final PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== Analytics ====================
    // NOTE: no Booking/Payment aggregation logic was specified for this
    // migration pass, so these three analytics endpoints intentionally stay
    // as illustrative static data (unchanged from the previous mock), same
    // as before. Wiring up real revenue aggregation queries against
    // BookingRepository/CouponRepository is a follow-up task.

    public AnalyticsResponse getRevenueSummary() {
        return AnalyticsResponse.builder()
                .totalRevenue(new BigDecimal("4850000.00"))
                .averageDailyRate(new BigDecimal("18500.00"))
                .totalNights(1240)
                .pendingBalance(new BigDecimal("720000.00"))
                .currency("INR")
                .period(new AnalyticsResponse.PeriodInfo("2026-01-01", "2026-12-31"))
                .build();
    }

    public List<BookingSourceResponse> getBookingSources() {
        return Arrays.asList(
                BookingSourceResponse.builder().source("direct").label("Direct").count(85).revenue(new BigDecimal("2125000.00")).percentage(43.8).build(),
                BookingSourceResponse.builder().source("airbnb").label("Airbnb").count(32).revenue(new BigDecimal("824000.00")).percentage(17.0).build(),
                BookingSourceResponse.builder().source("bookingCom").label("Booking.com").count(28).revenue(new BigDecimal("706000.00")).percentage(14.6).build(),
                BookingSourceResponse.builder().source("agoda").label("Agoda").count(18).revenue(new BigDecimal("458000.00")).percentage(9.4).build(),
                BookingSourceResponse.builder().source("makemytrip").label("MakeMyTrip").count(22).revenue(new BigDecimal("556000.00")).percentage(11.5).build(),
                BookingSourceResponse.builder().source("goibibo").label("Goibibo").count(8).revenue(new BigDecimal("186000.00")).percentage(3.8).build()
        );
    }

    public List<PropertyRevenueResponse> getResortRevenueTable() {
        return Arrays.asList(
                PropertyRevenueResponse.builder().propertyId("PROP-001").propertyName("Whispering Valleys Sanctuary").totalBookings(48).totalRevenue(new BigDecimal("1820000.00")).occupancyRate(72.5).averageDailyRate(new BigDecimal("19500.00")).build(),
                PropertyRevenueResponse.builder().propertyId("PROP-002").propertyName("Azure Sands Coastal Villa").totalBookings(42).totalRevenue(new BigDecimal("1560000.00")).occupancyRate(68.3).averageDailyRate(new BigDecimal("21000.00")).build(),
                PropertyRevenueResponse.builder().propertyId("PROP-003").propertyName("Cloud-kissed Mountain Manor").totalBookings(35).totalRevenue(new BigDecimal("980000.00")).occupancyRate(55.1).averageDailyRate(new BigDecimal("16500.00")).build(),
                PropertyRevenueResponse.builder().propertyId("PROP-004").propertyName("Forest Glade Wilderness Retreat").totalBookings(28).totalRevenue(new BigDecimal("490000.00")).occupancyRate(42.8).averageDailyRate(new BigDecimal("14000.00")).build()
        );
    }

    // ==================== Settings ====================

    public GlobalSettings getSettings() {
        AppSettings settings = appSettingsRepository.findById(APP_SETTINGS_ID)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "AppSettings singleton row (id=1) not found. It should have been seeded by " +
                                "V2__extend_schema_for_live_services.sql."));
        return toGlobalSettings(settings);
    }

    @Transactional
    public GlobalSettings updateSettings(GlobalSettingsUpdateRequest request) {
        AppSettings settings = appSettingsRepository.findById(APP_SETTINGS_ID)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "AppSettings singleton row (id=1) not found."));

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

    /**
     * Historically this wiped and reseeded every in-memory map. Now that seed
     * data lives permanently in Flyway migrations and {@code DataSeeder}
     * (not in application code), there is nothing left to "reseed" here, and
     * wiping users/properties/roles would violate FK constraints from
     * bookings/approval_requests/audit_logs/etc. The only genuinely
     * transient, purely-demo state left is the approvals queue, so a
     * "factory reset" now just clears pending/resolved approval requests.
     */
    @Transactional
    public void factoryReset() {
        approvalRequestRepository.deleteAll();
    }

    public SchemaResponse getSchema() {
        int rolePermissionsCount = roleDefinitionRepository.findAll().stream()
                .mapToInt(r -> r.getPermissions() != null ? r.getPermissions().size() : 0)
                .sum();

        List<SchemaResponse.TableInfo> tables = Arrays.asList(
                table("users", (int) userRepository.count(),
                        "id", "name", "email", "password_hash", "role", "status", "created_at", "last_login_at"),
                table("properties", (int) propertyRepository.count(),
                        "id", "name", "tagline", "description", "location", "base_price_weekday", "base_price_weekend", "state", "city", "created_at"),
                table("bookings", (int) bookingRepository.count(),
                        "id", "property_id", "guest_name", "guest_email", "start_date", "end_date", "status", "total_amount", "created_at"),
                table("calendar_blocks", (int) calendarBlockRepository.count(),
                        "id", "property_id", "start_date", "end_date", "reason", "notes", "blocked_by"),
                table("coupons", (int) couponRepository.count(),
                        "id", "code", "type", "value", "expiry_date", "usage_limit", "usage_count", "is_active"),
                table("pricing_rules", (int) pricingRuleRepository.count(),
                        "id", "property_id", "name", "start_date", "end_date", "weekday_price", "weekend_price", "multiplier", "is_active"),
                table("ota_channels", (int) otaConfigRepository.count(),
                        "id", "channel_name", "last_sync_time", "status", "conflicts_count", "sync_enabled"),
                // "rooms" isn't a real distinct table in this schema; housekeeping_tasks is
                // the closest real analog, so we surface its row count here as an approximation.
                table("rooms", (int) housekeepingTaskRepository.count(),
                        "id", "property_id", "name", "housekeeping_status", "assigned_staff", "notes", "last_updated"),
                table("approval_requests", (int) approvalRequestRepository.count(),
                        "id", "resource_type", "resource_id", "action", "payload", "requested_by", "approved_by", "status", "created_at", "resolved_at"),
                table("audit_logs", (int) auditLogRepository.count(),
                        "id", "user_id", "action", "target_type", "target_id", "details", "timestamp"),
                table("role_definitions", (int) roleDefinitionRepository.count(),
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
    // Pure logic only, no real file storage yet (a separate future step).

    public ImageUploadResponse uploadImage(String filename, long size, String mimeType) {
        return ImageUploadResponse.builder()
                .url("https://api.vspnest.com/uploads/temp/" + filename)
                .filename(filename)
                .size(size)
                .mimeType(mimeType)
                .build();
    }

    public List<ImageUploadResponse> uploadGallery(String[] filenames, long[] sizes, String[] mimeTypes) {
        List<ImageUploadResponse> result = new ArrayList<>();
        for (int i = 0; i < filenames.length; i++) {
            result.add(ImageUploadResponse.builder()
                    .url("https://api.vspnest.com/uploads/temp/" + filenames[i])
                    .filename(filenames[i])
                    .size(sizes[i])
                    .mimeType(mimeTypes[i])
                    .build());
        }
        return result;
    }

    // ==================== Properties CRUD ====================

    public List<PropertyResponse> getProperties() {
        return propertyRepository.findAll().stream()
                .map(this::toPropertyResponse)
                .collect(Collectors.toList());
    }

    public PropertyResponse getProperty(String id) {
        Property property = propertyRepository.findById(parseLongId(id, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property", "id", id));
        return toPropertyResponse(property);
    }

    @Transactional
    public PropertyResponse createProperty(String name, String tagline, String description, String location,
                                           String state, String city, BigDecimal basePriceWeekday,
                                           BigDecimal basePriceWeekend, BigDecimal extraGuestCharge,
                                           BigDecimal cleaningFee, String imageFilename, String[] galleryFilenames,
                                           String amenitiesJson, String rulesJson) {

        List<AmenityItem> amenityList = parseAmenities(amenitiesJson);
        List<String> rulesList = parseRules(rulesJson);

        // NOTE: PropertyCreateRequest (and this method's parameter list) doesn't
        // capture propertyType/maxGuests/bedrooms/bathrooms, but the `properties`
        // table requires them NOT NULL. We fall back to sensible defaults here;
        // a follow-up should extend the create form/DTO to collect these.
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
                .isActive(true)
                .isAvailable(true)
                .amenities(writeAmenities(amenityList))
                .houseRules(writeRules(rulesList))
                .build();

        // Save first so we have a generated id to build the image URLs with.
        property = propertyRepository.save(property);

        List<PropertyImage> images = new ArrayList<>();
        if (imageFilename != null) {
            images.add(PropertyImage.builder()
                    .property(property)
                    .imageUrl("https://api.vspnest.com/uploads/properties/" + property.getId() + "/" + imageFilename)
                    .isPrimary(true)
                    .sortOrder(0)
                    .build());
        }

        if (galleryFilenames != null) {
            int sortOrder = 1;
            for (String galleryFilename : galleryFilenames) {
                images.add(PropertyImage.builder()
                        .property(property)
                        .imageUrl("https://api.vspnest.com/uploads/properties/" + property.getId() + "/" + galleryFilename)
                        .isPrimary(false)
                        .sortOrder(sortOrder++)
                        .build());
            }
        }

        property.setImages(images);
        property = propertyRepository.save(property);

        return toPropertyResponse(property);
    }

    @Transactional
    public PropertyResponse updateProperty(String id, String name, String tagline, String description,
                                           String location, String state, String city,
                                           BigDecimal basePriceWeekday, BigDecimal basePriceWeekend,
                                           BigDecimal extraGuestCharge, BigDecimal cleaningFee,
                                           String imageFilename, String[] galleryFilenames,
                                           String amenitiesJson, String rulesJson,
                                           String galleryUrlsToRemoveJson) {

        Property property = propertyRepository.findById(parseLongId(id, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property", "id", id));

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

        if (imageFilename != null) {
            // Demote any existing primary image(s); the new upload becomes primary.
            for (PropertyImage image : images) {
                if (Boolean.TRUE.equals(image.getIsPrimary())) {
                    image.setIsPrimary(false);
                }
            }
            images.add(PropertyImage.builder()
                    .property(property)
                    .imageUrl("https://api.vspnest.com/uploads/properties/" + property.getId() + "/" + imageFilename)
                    .isPrimary(true)
                    .sortOrder(0)
                    .build());
        }

        if (galleryFilenames != null) {
            int nextSortOrder = images.stream()
                    .mapToInt(image -> image.getSortOrder() != null ? image.getSortOrder() : 0)
                    .max()
                    .orElse(0) + 1;
            for (String galleryFilename : galleryFilenames) {
                images.add(PropertyImage.builder()
                        .property(property)
                        .imageUrl("https://api.vspnest.com/uploads/properties/" + property.getId() + "/" + galleryFilename)
                        .isPrimary(false)
                        .sortOrder(nextSortOrder++)
                        .build());
            }
        }

        if (galleryUrlsToRemoveJson != null) {
            try {
                List<String> removeUrls = objectMapper.readValue(galleryUrlsToRemoveJson, new TypeReference<List<String>>() {});
                images.removeIf(image -> removeUrls.contains(image.getImageUrl()));
            } catch (Exception ignored) {
                // malformed removal list: ignore, mirrors previous mock behavior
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
    public void deleteProperty(String id) {
        Long propertyId = parseLongId(id, "Property");
        if (!propertyRepository.existsById(propertyId)) {
            throw new ResourceNotFoundException("Property", "id", id);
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

    public Map<String, Object> getUsers(String role, String status, String search, int page, int pageSize) {
        Role roleEnum = role != null ? apiStringToRole(role) : null;
        String searchPattern = (search != null && !search.isEmpty()) ? "%" + search + "%" : null;

        List<User> users;
        if (searchPattern != null) {
            users = userRepository.searchUsers(searchPattern, roleEnum);
        } else if (roleEnum != null) {
            users = userRepository.findByRole(roleEnum);
        } else {
            users = userRepository.findAll();
        }

        List<UserResponse> filtered = users.stream()
                .map(this::toUserResponse)
                .filter(u -> status == null || status.equals(u.getStatus()))
                .collect(Collectors.toList());

        int total = filtered.size();
        int totalPages = (int) Math.ceil((double) total / pageSize);
        int fromIndex = (page - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        List<UserResponse> pageItems = fromIndex >= total ? Collections.emptyList() : filtered.subList(fromIndex, toIndex);

        PaginationInfo pagination = PaginationInfo.builder()
                .total(total)
                .page(page)
                .pageSize(pageSize)
                .totalPages(totalPages)
                .build();

        Map<String, Object> result = new HashMap<>();
        result.put("users", pageItems);
        result.put("pagination", pagination);
        return result;
    }

    @Transactional
    public Map<String, Object> createUser(String name, String email, String password, String phone,
                                          String role, String status) {
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("A user with this email already exists.");
        }

        Role roleEnum = apiStringToRole(role);

        User user = User.builder()
                .name(name)
                .email(email)
                .password(passwordEncoder.encode(password))
                .phone(phone)
                .role(roleEnum)
                .isActive(true)
                .build();

        user = userRepository.save(user);

        // User#onCreate() (@PrePersist) always forces isActive=true on insert, so an
        // explicit "inactive" request has to be applied as a second update.
        if ("inactive".equals(status)) {
            user.setActive(false);
            user = userRepository.save(user);
        }

        UserResponse userResponse = toUserResponse(user);

        Map<String, Object> result = new HashMap<>();
        result.put("user", userResponse);
        result.put("roleLabel", userResponse.getRoleLabel());
        return result;
    }

    public Map<String, Object> getUser(String id) {
        Long userId = parseLongId(id, "User");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        UserResponse detail = toUserResponse(user);
        detail.setAuditLog(auditLogRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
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
    public Map<String, Object> updateUser(String id, String name, String phone, String status, String role) {
        Long userId = parseLongId(id, "User");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        if (name != null) user.setName(name);
        if (phone != null) user.setPhone(phone);
        if (status != null) user.setActive("active".equals(status));
        if (role != null) user.setRole(apiStringToRole(role));

        user = userRepository.save(user);

        Map<String, Object> result = new HashMap<>();
        result.put("user", toUserResponse(user));
        return result;
    }

    /**
     * The mock version hard-removed the user from its map, but the controller's
     * success message has always said "deactivated and archived" — and a real
     * hard delete here would violate FK constraints from bookings/approvals/audit
     * logs referencing this user. So this now performs a soft delete
     * (isActive=false), which also matches the existing response message.
     */
    @Transactional
    public void deleteUser(String id) {
        Long userId = parseLongId(id, "User");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        if (user.getRole() == Role.SUPER_ADMIN) {
            long superAdminCount = userRepository.countByRole(Role.SUPER_ADMIN);
            if (superAdminCount <= 1) {
                throw new BadRequestException("LAST_SUPER_ADMIN");
            }
        }

        user.setActive(false);
        userRepository.save(user);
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
                // Not modeled yet on the User entity/schema:
                .lastLoginAt(null)
                .createdBy(null)
                .updatedBy(null)
                .build();
    }

    // ==================== Approvals ====================

    public List<ApprovalResponse> getApprovals() {
        return approvalRequestRepository.findAll().stream()
                .map(this::toApprovalResponse)
                .collect(Collectors.toList());
    }

    public Map<String, Object> getPendingApprovals() {
        List<ApprovalResponse> pending = approvalRequestRepository.findByStatus(ApprovalRequest.ApprovalStatus.PENDING).stream()
                .map(this::toApprovalResponse)
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("approvals", pending);
        result.put("totalPending", pending.size());
        return result;
    }

    @Transactional
    public Map<String, Object> resolveApproval(String id, ApprovalResolveRequest request) {
        Long approvalId = parseLongId(id, "ApprovalRequest");
        ApprovalRequest approval = approvalRequestRepository.findById(approvalId)
                .orElseThrow(() -> new ResourceNotFoundException("ApprovalRequest", "id", id));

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

        User currentUser = getCurrentUser();
        if (currentUser != null) {
            approval.setApprovedBy(currentUser);
        }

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

    public List<RoleResponse> getRoles() {
        return roleDefinitionRepository.findAll().stream()
                .map(this::toRoleResponse)
                .collect(Collectors.toList());
    }

    public RoleResponse getRole(String id) {
        RoleDefinition role = roleDefinitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", id));
        return toRoleResponse(role);
    }

    @Transactional
    public Map<String, Object> updateRole(String id, RoleUpdateRequest request) {
        RoleDefinition role = roleDefinitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", id));

        if (Boolean.TRUE.equals(role.getIsSystem())) {
            throw new BadRequestException("SYSTEM_ROLE_LOCKED");
        }

        if (request.getDisplayName() != null) role.setDisplayName(request.getDisplayName());
        if (request.getDescription() != null) role.setDescription(request.getDescription());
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

    public Map<String, Object> getAuditLogs(String userId, String action, String from, String to,
                                            int page, int pageSize) {
        LocalDateTime fromDateTime = (from != null) ? LocalDate.parse(from).atStartOfDay() : null;
        LocalDateTime toDateTime = (to != null) ? LocalDate.parse(to).atTime(23, 59, 59) : null;
        Long userIdLong = userId != null ? parseLongId(userId, "User") : null;

        List<AuditLogResponse> filtered = auditLogRepository.findAll().stream()
                .filter(log -> userIdLong == null || userIdLong.equals(log.getUserId()))
                .filter(log -> action == null || action.equals(log.getAction()))
                .filter(log -> fromDateTime == null || (log.getCreatedAt() != null && !log.getCreatedAt().isBefore(fromDateTime)))
                .filter(log -> toDateTime == null || (log.getCreatedAt() != null && !log.getCreatedAt().isAfter(toDateTime)))
                .sorted(Comparator.comparing(AuditLog::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toAuditLogResponse)
                .collect(Collectors.toList());

        int total = filtered.size();
        int totalPages = (int) Math.ceil((double) total / pageSize);
        int fromIndex = (page - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        List<AuditLogResponse> pageItems = fromIndex >= total ? Collections.emptyList() : filtered.subList(fromIndex, toIndex);

        PaginationInfo pagination = PaginationInfo.builder()
                .total(total)
                .page(page)
                .pageSize(pageSize)
                .totalPages(totalPages)
                .build();

        Map<String, Object> result = new HashMap<>();
        result.put("logs", pageItems);
        result.put("pagination", pagination);
        return result;
    }

    private AuditLogResponse toAuditLogResponse(AuditLog log) {
        String userName = null;
        String userRole = null;
        if (log.getUserId() != null) {
            User user = userRepository.findById(log.getUserId()).orElse(null);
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

    /** Resolves the authenticated principal set by JwtAuthenticationFilter, if any. */
    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof User) {
            return (User) authentication.getPrincipal();
        }
        return null;
    }

    // ==================== Bookings (cross-property) ====================

    public List<Map<String, Object>> getAllBookings() {
        return bookingRepository.findAll().stream()
                .map(b -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", String.valueOf(b.getId()));
                    map.put("propertyId", String.valueOf(b.getProperty().getId()));
                    map.put("propertyName", b.getProperty().getName());
                    map.put("guestName", b.getUser().getName());
                    map.put("guestEmail", b.getUser().getEmail());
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

    public List<Map<String, Object>> getAllNotifications() {
        return notificationRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toNotificationMap)
                .collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> createNotification(String title, String message, String type,
                                                    String referenceType, String referenceId) {
        Notification notification = Notification.builder()
                .title(title)
                .message(message)
                .type(type != null ? Notification.NotificationType.valueOf(type.toUpperCase()) : Notification.NotificationType.SYSTEM)
                .isRead(false)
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
    public void markNotificationRead(Long id) {
        notificationRepository.findById(id).ifPresent(n -> {
            n.setIsRead(true);
            notificationRepository.save(n);
        });
    }

    @Transactional
    public void deleteNotification(Long id) {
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
