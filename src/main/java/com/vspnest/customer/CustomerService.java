package com.vspnest.customer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import com.vspnest.customer.dto.*;
import com.vspnest.payment.Invoice;
import com.vspnest.payment.InvoiceRepository;
import com.vspnest.payment.Payment;
import com.vspnest.payment.PaymentRepository;
import com.vspnest.payment.Refund;
import com.vspnest.payment.RefundRepository;
import com.vspnest.pricing.PricingRule;
import com.vspnest.pricing.PricingRuleRepository;
import com.vspnest.property.Favorite;
import com.vspnest.property.FavoriteRepository;
import com.vspnest.property.Property;
import com.vspnest.property.PropertyImage;
import com.vspnest.property.PropertyRepository;
import com.vspnest.notification.Notification;
import com.vspnest.notification.NotificationRepository;
import com.vspnest.settings.AppSettings;
import com.vspnest.settings.AppSettingsRepository;
import com.vspnest.user.User;
import com.vspnest.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerService {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final PropertyRepository propertyRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final FavoriteRepository favoriteRepository;
    private final NotificationRepository notificationRepository;
    private final ConciergeRequestRepository conciergeRequestRepository;
    private final InvoiceRepository invoiceRepository;
    private final RefundRepository refundRepository;
    private final CouponRepository couponRepository;
    private final CalendarBlockRepository calendarBlockRepository;
    private final PricingRuleRepository pricingRuleRepository;
    private final AppSettingsRepository appSettingsRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== Helpers ====================

    private Long parseId(String id, String resource) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException | NullPointerException e) {
            throw new ResourceNotFoundException(resource + " with ID " + id + " not found.");
        }
    }

    private User requireUser(String userId) {
        Long id = parseId(userId, "User");
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User with ID " + userId + " not found."));
    }

    private Long getTenantId(User user) {
        return user.getTenantId();
    }

    @SuppressWarnings("unchecked")
    private List<AmenityItem> parseAmenities(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            List<Map<String, String>> raw = objectMapper.readValue(json, new TypeReference<List<Map<String, String>>>() {});
            List<AmenityItem> result = new ArrayList<>();
            for (Map<String, String> m : raw) {
                result.add(AmenityItem.builder()
                        .icon(m.get("icon"))
                        .label(m.get("label"))
                        .category(m.get("category"))
                        .build());
            }
            return result;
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

    private String primaryImage(Property property) {
        if (property.getImages() == null || property.getImages().isEmpty()) return null;
        return property.getImages().stream()
                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                .findFirst()
                .map(PropertyImage::getImageUrl)
                .orElse(property.getImages().get(0).getImageUrl());
    }

    private List<String> galleryImages(Property property) {
        if (property.getImages() == null) return Collections.emptyList();
        return property.getImages().stream()
                .filter(img -> !Boolean.TRUE.equals(img.getIsPrimary()))
                .sorted(Comparator.comparing(img -> img.getSortOrder() != null ? img.getSortOrder() : 0))
                .map(PropertyImage::getImageUrl)
                .collect(Collectors.toList());
    }

    private PropertyListItem toListItem(Property p, String userId, Long tenantId) {
        List<String> rules = parseRules(p.getHouseRules());
        return PropertyListItem.builder()
                .id(String.valueOf(p.getId()))
                .name(p.getName())
                .tagline(p.getTagline())
                .description(p.getDescription())
                .location(p.getLocation())
                .state(p.getState())
                .city(p.getCity())
                .category(p.getCategory())
                .basePriceWeekday(p.getBasePriceWeekday())
                .basePriceWeekend(p.getBasePriceWeekend())
                .extraGuestCharge(p.getExtraGuestCharge())
                .cleaningFee(p.getCleaningFee())
                .image(primaryImage(p))
                .gallery(galleryImages(p))
                .amenities(parseAmenities(p.getAmenities()))
                .rules(rules)
                .rating(p.getRating() != null ? p.getRating().doubleValue() : 0.0)
                .reviewCount(p.getReviewCount())
                .isAvailable(p.getIsAvailable())
                .isSaved(userId != null && favoriteRepository.existsByUserIdAndPropertyIdAndSuperAdminId(parseId(userId, "User"), p.getId(), tenantId))
                .build();
    }

    private PropertyDetailResponse toDetailResponse(Property p, String userId, Long tenantId) {
        List<String> rules = parseRules(p.getHouseRules());
        List<CouponSummary> availableCoupons = couponRepository.findActiveBySuperAdminId(LocalDateTime.now(), tenantId).stream()
                .map(this::toCouponSummary)
                .collect(Collectors.toList());

        return PropertyDetailResponse.builder()
                .id(String.valueOf(p.getId()))
                .name(p.getName())
                .tagline(p.getTagline())
                .description(p.getDescription())
                .location(p.getLocation())
                .state(p.getState())
                .city(p.getCity())
                .category(p.getCategory())
                .basePriceWeekday(p.getBasePriceWeekday())
                .basePriceWeekend(p.getBasePriceWeekend())
                .extraGuestCharge(p.getExtraGuestCharge())
                .cleaningFee(p.getCleaningFee())
                .image(primaryImage(p))
                .gallery(galleryImages(p))
                .amenities(parseAmenities(p.getAmenities()))
                .rules(rules)
                .rating(p.getRating() != null ? p.getRating().doubleValue() : 0.0)
                .reviewCount(p.getReviewCount())
                .isAvailable(p.getIsAvailable())
                .isSaved(userId != null && favoriteRepository.existsByUserIdAndPropertyIdAndSuperAdminId(parseId(userId, "User"), p.getId(), tenantId))
                .houseRules(String.join("\n", rules))
                .checkInTime(p.getCheckInTime())
                .checkOutTime(p.getCheckOutTime())
                .areaSqm(p.getAreaSqm() != null ? p.getAreaSqm().intValue() : null)
                .maxGuests(p.getMaxGuests())
                .bedrooms(p.getBedrooms())
                .bathrooms(p.getBathrooms())
                .reviews(Collections.emptyList())
                .availableCoupons(availableCoupons)
                .build();
    }

    private CouponSummary toCouponSummary(Coupon c) {
        return CouponSummary.builder()
                .id(String.valueOf(c.getId()))
                .code(c.getCode())
                .description(c.getDescription())
                .discountType(c.getDiscountType().name())
                .discountValue(c.getDiscountValue())
                .minBookingAmount(c.getMinBookingAmount())
                .validUntil(c.getValidUntil() != null ? c.getValidUntil().format(DATE_FMT) : null)
                .build();
    }

    private BookingResponse toBookingResponse(Booking b) {
        Property property = b.getProperty();
        User bookingUser = b.getUser();
        String couponCode = null;
        if (b.getCouponId() != null) {
            couponCode = couponRepository.findById(b.getCouponId()).map(Coupon::getCode).orElse(null);
        }
        String paymentStatus = paymentRepository.findByBookingIdAndSuperAdminId(b.getId(), b.getSuperAdminId()).stream()
                .max(Comparator.comparing(Payment::getCreatedAt))
                .map(p -> p.getPaymentStatus().name())
                .orElse("PENDING");

        int nights = 0;
        if (b.getCheckInDate() != null && b.getCheckOutDate() != null) {
            nights = (int) b.getCheckInDate().until(b.getCheckOutDate(), java.time.temporal.ChronoUnit.DAYS);
        }

        return BookingResponse.builder()
                .id(String.valueOf(b.getId()))
                .propertyId(String.valueOf(property.getId()))
                .propertyName(property.getName())
                .propertyImage(primaryImage(property))
                .guestName(bookingUser != null ? bookingUser.getName() : null)
                .guestEmail(bookingUser != null ? bookingUser.getEmail() : null)
                .guestPhone(bookingUser != null ? bookingUser.getPhone() : null)
                .checkInDate(b.getCheckInDate() != null ? b.getCheckInDate().format(DATE_FMT) : null)
                .checkOutDate(b.getCheckOutDate() != null ? b.getCheckOutDate().format(DATE_FMT) : null)
                .guestsCount(b.getGuestsCount())
                .nightsCount(nights)
                .baseAmount(b.getTotalAmount() != null ? b.getTotalAmount().add(b.getDiscountAmount() != null ? b.getDiscountAmount() : BigDecimal.ZERO) : BigDecimal.ZERO)
                .extraGuestAmount(BigDecimal.ZERO)
                .cleaningAmount(BigDecimal.ZERO)
                .discountAmount(b.getDiscountAmount())
                .taxAmount(BigDecimal.ZERO)
                .totalAmount(b.getTotalAmount())
                .advancePaidAmount(b.getTotalAmount())
                .balanceAmount(BigDecimal.ZERO)
                .status(b.getStatus().name())
                .specialRequests(b.getSpecialRequests())
                .couponCode(couponCode)
                .otaPlatform(b.getOtaPlatform())
                .cancellationReason(null)
                .refundAmount(null)
                .createdAt(b.getCreatedAt() != null ? b.getCreatedAt().format(ISO_FMT) : null)
                .updatedAt(b.getUpdatedAt() != null ? b.getUpdatedAt().format(ISO_FMT) : null)
                .paymentStatus(paymentStatus)
                .build();
    }

    private PaymentResponse toPaymentResponse(Payment p) {
        return PaymentResponse.builder()
                .id(String.valueOf(p.getId()))
                .bookingId(String.valueOf(p.getBooking().getId()))
                .amount(p.getAmount())
                .paymentMethod(p.getPaymentMethod())
                .paymentStatus(p.getPaymentStatus().name())
                .transactionId(p.getTransactionId())
                .paidAt(p.getPaidAt() != null ? p.getPaidAt().format(ISO_FMT) : null)
                .build();
    }

    private NotificationResponse toNotificationResponse(Notification n) {
        return NotificationResponse.builder()
                .id(String.valueOf(n.getId()))
                .title(n.getTitle())
                .message(n.getMessage())
                .type(n.getType().name().toLowerCase())
                .isRead(n.getIsRead())
                .referenceType(n.getReferenceType())
                .referenceId(n.getReferenceId() != null ? String.valueOf(n.getReferenceId()) : null)
                .createdAt(n.getCreatedAt() != null ? n.getCreatedAt().format(ISO_FMT) : null)
                .build();
    }

    private ConciergeRequestResponse toConciergeResponse(ConciergeRequest c) {
        return ConciergeRequestResponse.builder()
                .id(String.valueOf(c.getId()))
                .requestType(c.getRequestType().name())
                .description(c.getDescription())
                .status(c.getStatus().name())
                .preferredDateTime(c.getPreferredDateTime() != null ? c.getPreferredDateTime().format(ISO_FMT) : null)
                .createdAt(c.getCreatedAt() != null ? c.getCreatedAt().format(ISO_FMT) : null)
                .updatedAt(c.getUpdatedAt() != null ? c.getUpdatedAt().format(ISO_FMT) : null)
                .build();
    }

    private InvoiceResponse toInvoiceResponse(Invoice inv) {
        return InvoiceResponse.builder()
                .id(String.valueOf(inv.getId()))
                .invoiceNumber(inv.getInvoiceNumber())
                .bookingId(String.valueOf(inv.getBooking().getId()))
                .subtotal(inv.getSubtotal())
                .taxAmount(inv.getTaxAmount())
                .discountAmount(inv.getDiscountAmount())
                .totalAmount(inv.getTotalAmount())
                .status(inv.getStatus().name())
                .dueDate(inv.getDueDate() != null ? inv.getDueDate().format(DATE_FMT) : null)
                .paidAt(inv.getPaidAt() != null ? inv.getPaidAt().format(ISO_FMT) : null)
                .createdAt(inv.getCreatedAt() != null ? inv.getCreatedAt().format(ISO_FMT) : null)
                .build();
    }

    private FavoriteResponse toFavoriteResponse(Favorite f) {
        Property p = f.getProperty();
        return FavoriteResponse.builder()
                .id(String.valueOf(f.getId()))
                .propertyId(String.valueOf(p.getId()))
                .propertyName(p.getName())
                .propertyImage(primaryImage(p))
                .pricePerNight(p.getBasePriceWeekday())
                .location(p.getLocation())
                .createdAt(f.getCreatedAt() != null ? f.getCreatedAt().format(ISO_FMT) : null)
                .build();
    }

    // ==================== Properties ====================

    public List<PropertyListItem> listProperties(User user, String search, String state, String city, String category) {
        Long tenantId = getTenantId(user);
        return propertyRepository.findByIsActiveTrueAndSuperAdminId(tenantId).stream()
                .filter(p -> search == null || search.isEmpty()
                        || p.getName().toLowerCase().contains(search.toLowerCase())
                        || (p.getLocation() != null && p.getLocation().toLowerCase().contains(search.toLowerCase())))
                .filter(p -> state == null || state.isEmpty() || state.equals(p.getState()))
                .filter(p -> city == null || city.isEmpty() || city.equals(p.getCity()))
                .filter(p -> category == null || category.isEmpty() || category.equals(p.getCategory()))
                .map(p -> toListItem(p, String.valueOf(user.getId()), tenantId))
                .collect(Collectors.toList());
    }

    public PropertyDetailResponse getPropertyDetail(String id, User user) {
        Long tenantId = getTenantId(user);
        Property property = propertyRepository.findById(parseId(id, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + id + " not found."));
        if (!property.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Property with ID " + id + " not found.");
        }
        return toDetailResponse(property, String.valueOf(user.getId()), tenantId);
    }

    // ==================== Coupons ====================

    public List<CouponSummary> listCoupons(User user) {
        Long tenantId = getTenantId(user);
        return couponRepository.findActiveBySuperAdminId(LocalDateTime.now(), tenantId).stream()
                .map(this::toCouponSummary)
                .collect(Collectors.toList());
    }

    public CouponValidateResponse validateCoupon(User user, CouponValidateRequest request) {
        Long tenantId = getTenantId(user);
        Optional<Coupon> couponOpt = couponRepository.findByCodeAndSuperAdminId(request.getCode(), tenantId);
        if (couponOpt.isEmpty() || !Boolean.TRUE.equals(couponOpt.get().getIsActive())) {
            return CouponValidateResponse.builder()
                    .code(request.getCode()).isValid(false)
                    .error("Coupon has expired or is no longer active.").build();
        }

        Coupon coupon = couponOpt.get();

        if (request.getSubtotal() != null && coupon.getMinBookingAmount() != null
                && request.getSubtotal().compareTo(coupon.getMinBookingAmount()) < 0) {
            return CouponValidateResponse.builder()
                    .code(coupon.getCode()).isValid(false)
                    .error("Minimum booking value of ₹" + coupon.getMinBookingAmount()
                            + " required. Current subtotal: ₹" + request.getSubtotal() + ".").build();
        }

        BigDecimal discountAmount = computeDiscount(coupon, request.getSubtotal());

        return CouponValidateResponse.builder()
                .code(coupon.getCode())
                .type(coupon.getDiscountType().name().toLowerCase())
                .value(coupon.getDiscountValue())
                .discountAmount(discountAmount)
                .description(coupon.getDescription())
                .isValid(true)
                .build();
    }

    private BigDecimal computeDiscount(Coupon coupon, BigDecimal subtotal) {
        if (subtotal == null) return BigDecimal.ZERO;
        if (coupon.getDiscountType() == Coupon.DiscountType.PERCENTAGE) {
            return subtotal.multiply(coupon.getDiscountValue()).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        } else {
            return coupon.getDiscountValue();
        }
    }

    // ==================== Bookings ====================

    @Transactional
    public BookingResponse createBooking(User user, BookingCreateRequest request) {
        Long tenantId = getTenantId(user);
        Property property = propertyRepository.findById(parseId(request.getPropertyId(), "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + request.getPropertyId() + " not found."));

        if (!property.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Property with ID " + request.getPropertyId() + " not found.");
        }

        if (request.getCheckInDate() == null || request.getCheckOutDate() == null) {
            throw new BadRequestException("Check-in and check-out dates are required.");
        }

        LocalDate checkIn = LocalDate.parse(request.getCheckInDate(), DATE_FMT);
        LocalDate checkOut = LocalDate.parse(request.getCheckOutDate(), DATE_FMT);

        if (!checkOut.isAfter(checkIn)) {
            throw new BadRequestException("Check-out date must be after check-in date.");
        }

        List<Booking> overlapping = bookingRepository.findOverlappingBookings(property.getId(), checkIn, checkOut, tenantId);
        if (!overlapping.isEmpty()) {
            throw new BadRequestException("Selected dates are not available. The property is booked or blocked during this period.");
        }
        List<CalendarBlock> overlappingBlocks = calendarBlockRepository.findOverlappingBlocks(property.getId(), checkIn, checkOut, tenantId);
        if (!overlappingBlocks.isEmpty()) {
            throw new BadRequestException("Selected dates are not available. The property is booked or blocked during this period.");
        }

        List<PricingRule> activeRules = pricingRuleRepository.findByPropertyIdAndSuperAdminId(property.getId(), tenantId).stream()
                .filter(r -> Boolean.TRUE.equals(r.getIsActive()))
                .collect(Collectors.toList());

        int nights = (int) checkIn.until(checkOut, java.time.temporal.ChronoUnit.DAYS);
        BigDecimal baseAmount = BigDecimal.ZERO;
        BigDecimal subtotalMultiplied = BigDecimal.ZERO;

        LocalDate cursor = checkIn;
        while (cursor.isBefore(checkOut)) {
            boolean isWeekend = cursor.getDayOfWeek() == DayOfWeek.FRIDAY || cursor.getDayOfWeek() == DayOfWeek.SATURDAY;
            BigDecimal nightPrice = isWeekend ? property.getBasePriceWeekend() : property.getBasePriceWeekday();
            if (nightPrice == null) nightPrice = property.getPricePerNight();
            baseAmount = baseAmount.add(nightPrice);

            String mmdd = String.format("%02d-%02d", cursor.getMonthValue(), cursor.getDayOfMonth());
            BigDecimal multiplier = activeRules.stream()
                    .filter(r -> isDateInRange(mmdd, r.getStartDate(), r.getEndDate()))
                    .map(PricingRule::getMultiplier)
                    .filter(m -> m != null)
                    .max(Comparator.naturalOrder())
                    .orElse(BigDecimal.ONE);
            subtotalMultiplied = subtotalMultiplied.add(nightPrice.multiply(multiplier));

            cursor = cursor.plusDays(1);
        }

        int guests = request.getGuestsCount() != null ? request.getGuestsCount() : 1;
        int maxGuests = property.getMaxGuests() != null ? property.getMaxGuests() : 2;
        BigDecimal extraGuestAmount = BigDecimal.ZERO;
        if (guests > maxGuests && property.getExtraGuestCharge() != null) {
            extraGuestAmount = property.getExtraGuestCharge()
                    .multiply(BigDecimal.valueOf(guests - maxGuests))
                    .multiply(BigDecimal.valueOf(nights));
        }

        BigDecimal cleaningFee = property.getCleaningFee() != null ? property.getCleaningFee() : BigDecimal.ZERO;

        BigDecimal discountAmount = BigDecimal.ZERO;
        Long couponId = null;
        String couponCode = request.getCouponCode();
        if (couponCode != null && !couponCode.isEmpty()) {
            Optional<Coupon> couponOpt = couponRepository.findByCodeAndSuperAdminId(couponCode, tenantId);
            if (couponOpt.isPresent()) {
                Coupon coupon = couponOpt.get();
                if (Boolean.TRUE.equals(coupon.getIsActive())
                        && (coupon.getMinBookingAmount() == null || subtotalMultiplied.compareTo(coupon.getMinBookingAmount()) >= 0)) {
                    discountAmount = computeDiscount(coupon, subtotalMultiplied);
                    couponId = coupon.getId();
                }
            }
        }

        BigDecimal taxableAmount = subtotalMultiplied.add(extraGuestAmount).add(cleaningFee).subtract(discountAmount);
        if (taxableAmount.compareTo(BigDecimal.ZERO) < 0) taxableAmount = BigDecimal.ZERO;

        AppSettings settings = appSettingsRepository.findBySuperAdminId(tenantId)
                .orElse(null);
        int taxRatePct = settings != null && settings.getTaxRate() != null
                ? settings.getTaxRate().intValue() : 18;
        int depositRatePct = settings != null && settings.getDepositRate() != null
                ? settings.getDepositRate().intValue() : 30;

        BigDecimal taxAmount = taxableAmount.multiply(BigDecimal.valueOf(taxRatePct))
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = taxableAmount.add(taxAmount);
        BigDecimal advancePaidAmount = totalAmount.multiply(BigDecimal.valueOf(depositRatePct))
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        Booking booking = Booking.builder()
                .user(user)
                .property(property)
                .checkInDate(checkIn)
                .checkOutDate(checkOut)
                .guestsCount(guests)
                .totalAmount(totalAmount)
                .status(Booking.BookingStatus.CONFIRMED)
                .specialRequests(request.getSpecialRequests())
                .couponId(couponId)
                .discountAmount(discountAmount)
                .superAdminId(tenantId)
                .build();

        booking = bookingRepository.save(booking);

        BigDecimal balanceAmount = totalAmount.subtract(advancePaidAmount);
        BookingResponse resp = toBookingResponse(booking);
        resp.setNightsCount(nights);
        resp.setBaseAmount(baseAmount);
        resp.setExtraGuestAmount(extraGuestAmount);
        resp.setCleaningAmount(cleaningFee);
        resp.setTaxAmount(taxAmount);
        resp.setAdvancePaidAmount(advancePaidAmount);
        resp.setBalanceAmount(balanceAmount);
        return resp;
    }

    private boolean isDateInRange(String mmdd, String rangeStart, String rangeEnd) {
        try {
            int cmpStart = mmdd.compareTo(rangeStart);
            int cmpEnd = mmdd.compareTo(rangeEnd);
            if (rangeStart.compareTo(rangeEnd) <= 0) {
                return cmpStart >= 0 && cmpEnd <= 0;
            } else {
                return cmpStart >= 0 || cmpEnd <= 0;
            }
        } catch (Exception e) {
            return false;
        }
    }

    public Map<String, Object> listMyBookings(User user, String status, int page, int pageSize) {
        Long tenantId = getTenantId(user);
        List<BookingResponse> filtered = bookingRepository.findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId).stream()
                .map(this::toBookingResponse)
                .filter(b -> status == null || status.isEmpty() || status.equalsIgnoreCase(b.getStatus()))
                .collect(Collectors.toList());

        int total = filtered.size();
        int fromIndex = (page - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        Page<BookingResponse> bookingPage = new PageImpl<>(
            fromIndex >= total ? Collections.emptyList() : filtered.subList(fromIndex, toIndex),
            PageRequest.of(page - 1, pageSize),
            total
        );

        Map<String, Object> result = new HashMap<>();
        result.put("bookings", bookingPage.getContent());
        result.put("total", (int) bookingPage.getTotalElements());
        result.put("page", page);
        result.put("pageSize", pageSize);
        result.put("totalPages", bookingPage.getTotalPages());
        return result;
    }

    public BookingResponse getBooking(String id, User user) {
        Long tenantId = getTenantId(user);
        Booking booking = bookingRepository.findById(parseId(id, "Booking"))
                .orElseThrow(() -> new ResourceNotFoundException("Booking with ID " + id + " not found."));
        if (!booking.getUser().getId().equals(user.getId()) || !booking.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Booking with ID " + id + " not found.");
        }
        return toBookingResponse(booking);
    }

    @Transactional
    public Map<String, Object> cancelBooking(String id, CancelBookingRequest request, User user) {
        Long tenantId = getTenantId(user);
        Booking booking = bookingRepository.findById(parseId(id, "Booking"))
                .orElseThrow(() -> new ResourceNotFoundException("Booking with ID " + id + " not found."));

        if (!booking.getUser().getId().equals(user.getId()) || !booking.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Booking with ID " + id + " not found.");
        }

        if (booking.getStatus() == Booking.BookingStatus.CANCELLED) {
            throw new BadRequestException("Booking " + id + " is already cancelled.");
        }

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        BigDecimal refundAmount = booking.getTotalAmount();
        String now = LocalDateTime.now().format(ISO_FMT);

        List<Payment> payments = paymentRepository.findByBookingIdAndSuperAdminId(booking.getId(), tenantId);
        payments.stream()
                .max(Comparator.comparing(Payment::getCreatedAt))
                .ifPresent(payment -> {
                    payment.setPaymentStatus(Payment.PaymentStatus.REFUNDED);
                    paymentRepository.save(payment);
                });

        Refund refund = Refund.builder()
                .booking(booking)
                .user(booking.getUser())
                .amount(refundAmount)
                .reason(request.getReason())
                .status(Refund.RefundStatus.PENDING)
                .build();
        refundRepository.save(refund);

        Map<String, Object> result = new HashMap<>();
        result.put("bookingId", id);
        result.put("status", "CANCELLED");
        result.put("refundAmount", refundAmount);
        result.put("refundPercent", 100);
        result.put("cancelledAt", now);
        result.put("reason", request.getReason());
        return result;
    }

    // ==================== Payments ====================

    public PaymentResponse getPaymentForBooking(String bookingId, User user) {
        Long tenantId = getTenantId(user);
        Long id = parseId(bookingId, "Booking");
        Payment payment = paymentRepository.findByBookingIdAndSuperAdminId(id, tenantId).stream()
                .max(Comparator.comparing(Payment::getCreatedAt))
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for booking " + bookingId + "."));
        return toPaymentResponse(payment);
    }

    @Transactional
    public Map<String, Object> processPayment(String bookingId, String paymentMethod, User user) {
        Long tenantId = getTenantId(user);
        Booking booking = bookingRepository.findById(parseId(bookingId, "Booking"))
                .orElseThrow(() -> new ResourceNotFoundException("Booking with ID " + bookingId + " not found."));

        if (!booking.getUser().getId().equals(user.getId()) || !booking.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Booking with ID " + bookingId + " not found.");
        }

        String txnId = "TXN-" + String.format("%05d", new Random().nextInt(99999));
        BigDecimal amount = booking.getTotalAmount();

        Payment payment = Payment.builder()
                .booking(booking)
                .user(booking.getUser())
                .amount(amount)
                .paymentMethod(paymentMethod != null ? paymentMethod : "credit_card")
                .paymentStatus(Payment.PaymentStatus.COMPLETED)
                .transactionId(txnId)
                .paidAt(LocalDateTime.now())
                .build();
        payment = paymentRepository.save(payment);

        Map<String, Object> result = new HashMap<>();
        result.put("transactionId", txnId);
        result.put("amount", amount);
        result.put("paymentMethod", payment.getPaymentMethod());
        result.put("status", "COMPLETED");
        result.put("paidAt", payment.getPaidAt().format(ISO_FMT));
        return result;
    }

    // ==================== Favorites ====================

    public List<FavoriteResponse> listFavorites(User user) {
        Long tenantId = getTenantId(user);
        return favoriteRepository.findByUserIdAndSuperAdminId(user.getId(), tenantId).stream()
                .map(this::toFavoriteResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> addFavorite(User user, String propertyId) {
        Long tenantId = getTenantId(user);
        Property property = propertyRepository.findById(parseId(propertyId, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + propertyId + " not found."));

        if (!property.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Property with ID " + propertyId + " not found.");
        }

        if (favoriteRepository.existsByUserIdAndPropertyIdAndSuperAdminId(user.getId(), property.getId(), tenantId)) {
            throw new BadRequestException("Property is already in your favorites.");
        }

        Favorite favorite = Favorite.builder().user(user).property(property).superAdminId(tenantId).build();
        favoriteRepository.save(favorite);

        Map<String, Object> result = new HashMap<>();
        result.put("propertyId", propertyId);
        result.put("savedAt", LocalDateTime.now().format(ISO_FMT));
        return result;
    }

    @Transactional
    public String removeFavorite(User user, String propertyId) {
        Long tenantId = getTenantId(user);
        Property property = propertyRepository.findById(parseId(propertyId, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + propertyId + " not found."));

        if (!property.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Property with ID " + propertyId + " not found.");
        }

        if (!favoriteRepository.existsByUserIdAndPropertyIdAndSuperAdminId(user.getId(), property.getId(), tenantId)) {
            throw new ResourceNotFoundException("Favorite not found for property " + propertyId + ".");
        }
        favoriteRepository.deleteByUserIdAndPropertyIdAndSuperAdminId(user.getId(), property.getId(), tenantId);
        return property.getName();
    }

    // ==================== Profile ====================

    public UserProfileResponse getProfile(User user) {
        Long tenantId = getTenantId(user);
        List<Booking> bookings = bookingRepository.findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId);
        BigDecimal totalSpent = bookings.stream()
                .filter(b -> b.getStatus() != Booking.BookingStatus.CANCELLED)
                .map(Booking::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return UserProfileResponse.builder()
                .id(String.valueOf(user.getId()))
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().name().toLowerCase())
                .roleDisplayName(user.getRoleDisplayName())
                .profileImageUrl(user.getProfileImageUrl())
                .memberSince(user.getCreatedAt() != null ? user.getCreatedAt().format(ISO_FMT) : null)
                .totalBookings(bookings.size())
                .totalSpent(totalSpent)
                .build();
    }

    @Transactional
    public UserProfileResponse updateProfile(User user, UserProfileUpdateRequest request) {
        if (request.getName() != null) user.setName(request.getName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        userRepository.save(user);
        return getProfile(user);
    }

    @Transactional
    public void changePassword(User user, PasswordChangeRequest request) {
        if (request.getCurrentPassword() == null || request.getNewPassword() == null) {
            throw new BadRequestException("Current password and new password are required.");
        }
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (request.getNewPassword().length() < 6) {
            throw new BadRequestException("New password must be at least 6 characters long.");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    // ==================== Notifications ====================

    public Map<String, Object> listNotifications(User user) {
        Long tenantId = getTenantId(user);
        List<NotificationResponse> notifications = notificationRepository.findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId).stream()
                .map(this::toNotificationResponse)
                .collect(Collectors.toList());
        long unreadCount = notificationRepository.countByUserIdAndIsReadFalseAndSuperAdminId(user.getId(), tenantId);

        Map<String, Object> result = new HashMap<>();
        result.put("notifications", notifications);
        result.put("unreadCount", (int) unreadCount);
        return result;
    }

    @Transactional
    public void markNotificationRead(String id, User user) {
        Long tenantId = getTenantId(user);
        Notification notification = notificationRepository.findById(parseId(id, "Notification"))
                .orElseThrow(() -> new ResourceNotFoundException("Notification with ID " + id + " not found."));
        if (!notification.getUser().getId().equals(user.getId()) || !notification.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Notification with ID " + id + " not found.");
        }
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public List<NotificationResponse> markNotificationsRead(User user) {
        Long tenantId = getTenantId(user);
        List<Notification> notifications = notificationRepository.findByUserIdAndIsReadFalseAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId);
        notifications.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(notifications);
        return notifications.stream().map(this::toNotificationResponse).collect(Collectors.toList());
    }

    // ==================== Calendar ====================

    public CalendarResponse getCalendar(String propertyId, int month, int year, User user) {
        Long tenantId = getTenantId(user);
        Property property = propertyRepository.findById(parseId(propertyId, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + propertyId + " not found."));

        if (!property.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Property with ID " + propertyId + " not found.");
        }

        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        List<Booking> overlappingBookings = bookingRepository.findOverlappingBookings(property.getId(), start, end, tenantId);
        List<CalendarBlock> overlappingBlocks = calendarBlockRepository.findOverlappingBlocks(property.getId(), start, end, tenantId);

        List<String> available = new ArrayList<>();
        List<String> blocked = new ArrayList<>();
        List<String> booked = new ArrayList<>();

        int daysInMonth = start.lengthOfMonth();
        for (int i = 1; i <= daysInMonth; i++) {
            LocalDate date = LocalDate.of(year, month, i);
            String dateStr = date.format(DATE_FMT);

            boolean isBooked = overlappingBookings.stream()
                    .anyMatch(b -> !date.isBefore(b.getCheckInDate()) && date.isBefore(b.getCheckOutDate()));
            boolean isBlocked = overlappingBlocks.stream()
                    .anyMatch(cb -> !date.isBefore(cb.getStartDate()) && !date.isAfter(cb.getEndDate()));

            if (isBooked) {
                booked.add(dateStr);
            } else if (isBlocked) {
                blocked.add(dateStr);
            } else {
                available.add(dateStr);
            }
        }

        return CalendarResponse.builder()
                .propertyId(propertyId).month(month).year(year)
                .availableDates(available)
                .blockedDates(blocked)
                .bookedDates(booked)
                .minStay(1).maxStay(30).build();
    }

    // ==================== Pricing ====================

    public PricingTaxRateResponse getTaxRate(User user) {
        Long tenantId = getTenantId(user);
        AppSettings settings = appSettingsRepository.findBySuperAdminId(tenantId)
                .orElseThrow(() -> new IllegalStateException("AppSettings not found for tenant " + tenantId + "."));
        return PricingTaxRateResponse.builder()
                .taxRate(settings.getTaxRate() != null ? settings.getTaxRate().intValue() : 18)
                .taxLabel("GST")
                .currency(settings.getDefaultCurrency() != null ? settings.getDefaultCurrency() : "INR")
                .build();
    }

    public PricingDepositRateResponse getDepositRate(User user) {
        Long tenantId = getTenantId(user);
        AppSettings settings = appSettingsRepository.findBySuperAdminId(tenantId)
                .orElseThrow(() -> new IllegalStateException("AppSettings not found for tenant " + tenantId + "."));
        return PricingDepositRateResponse.builder()
                .depositRate(settings.getDepositRate() != null ? settings.getDepositRate().intValue() : 30)
                .depositLabel("Advance Booking Deposit")
                .build();
    }

    public List<Map<String, Object>> getSeasonalRules(String propertyId, User user) {
        Long tenantId = getTenantId(user);
        List<PricingRule> rules;
        if (propertyId != null && !propertyId.isBlank()) {
            rules = pricingRuleRepository.findByPropertyIdAndSuperAdminId(parseId(propertyId, "Property"), tenantId);
        } else {
            rules = pricingRuleRepository.findByPropertyIdAndSuperAdminId(null, tenantId);
        }
        return rules.stream().map(r -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", String.valueOf(r.getId()));
            map.put("name", r.getName());
            map.put("startDate", r.getStartDate());
            map.put("endDate", r.getEndDate());
            map.put("weekdayPrice", r.getWeekdayPrice());
            map.put("weekendPrice", r.getWeekendPrice());
            map.put("multiplier", r.getMultiplier() != null ? r.getMultiplier().doubleValue() : 1.0);
            map.put("isActive", r.getIsActive());
            return map;
        }).collect(Collectors.toList());
    }

    // ==================== Stats ====================

    public Map<String, Object> getStats(User user) {
        Long tenantId = getTenantId(user);
        List<Booking> userBookings = bookingRepository.findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId);
        int totalBookings = userBookings.size();
        int activeBookings = (int) userBookings.stream()
                .filter(b -> b.getStatus() == Booking.BookingStatus.CONFIRMED
                        || b.getStatus() == Booking.BookingStatus.CHECKED_IN
                        || b.getStatus() == Booking.BookingStatus.PENDING)
                .count();
        int completedStays = (int) userBookings.stream()
                .filter(b -> b.getStatus() == Booking.BookingStatus.CHECKED_OUT)
                .count();
        double totalSpent = userBookings.stream()
                .filter(b -> b.getTotalAmount() != null)
                .mapToDouble(b -> b.getTotalAmount().doubleValue())
                .sum();
        String lastBookingDate = userBookings.stream()
                .filter(b -> b.getCreatedAt() != null)
                .max(Comparator.comparing(Booking::getCreatedAt))
                .map(b -> b.getCreatedAt().format(ISO_FMT))
                .orElse(null);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalBookings", totalBookings);
        stats.put("activeBookings", activeBookings);
        stats.put("completedStays", completedStays);
        stats.put("totalSpent", totalSpent);
        stats.put("lastBookingDate", lastBookingDate);
        stats.put("favoritesCount", favoriteRepository.findByUserIdAndSuperAdminId(user.getId(), tenantId).size());
        return stats;
    }

    // ==================== Calendar Blocks ====================

    public List<Map<String, Object>> getCalendarBlocks(String propertyId, String from, String to, User user) {
        Long tenantId = getTenantId(user);
        Long propId = parseId(propertyId, "Property");
        List<CalendarBlock> blocks;
        if (from != null && to != null) {
            LocalDate fromDate = LocalDate.parse(from);
            LocalDate toDate = LocalDate.parse(to);
            blocks = calendarBlockRepository.findOverlappingBlocks(propId, fromDate, toDate, tenantId);
        } else {
            blocks = calendarBlockRepository.findByPropertyIdAndSuperAdminIdOrderByStartDateAsc(propId, tenantId);
        }
        return blocks.stream().map(b -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", String.valueOf(b.getId()));
            map.put("startDate", b.getStartDate() != null ? b.getStartDate().format(DATE_FMT) : null);
            map.put("endDate", b.getEndDate() != null ? b.getEndDate().format(DATE_FMT) : null);
            map.put("blockType", b.getBlockType() != null ? b.getBlockType().name() : null);
            map.put("reason", b.getReason());
            return map;
        }).collect(Collectors.toList());
    }

    // ==================== Availability ====================

    public Map<String, Object> getAvailability(String propertyId, String from, String to, User user) {
        Long tenantId = getTenantId(user);
        Long propId = parseId(propertyId, "Property");
        LocalDate fromDate = LocalDate.parse(from);
        LocalDate toDate = LocalDate.parse(to);

        List<LocalDate> blockedDates = calendarBlockRepository.findOverlappingBlocks(propId, fromDate, toDate, tenantId)
                .stream()
                .flatMap(b -> {
                    List<LocalDate> dates = new ArrayList<>();
                    LocalDate d = b.getStartDate();
                    while (!d.isAfter(b.getEndDate())) {
                        dates.add(d);
                        d = d.plusDays(1);
                    }
                    return dates.stream();
                })
                .distinct()
                .collect(Collectors.toList());

        List<LocalDate> bookedDates = bookingRepository.findOverlappingBookings(propId, fromDate, toDate, tenantId)
                .stream()
                .flatMap(b -> {
                    List<LocalDate> dates = new ArrayList<>();
                    LocalDate d = b.getCheckInDate();
                    while (d != null && !d.isAfter(b.getCheckOutDate())) {
                        dates.add(d);
                        d = d.plusDays(1);
                    }
                    return dates.stream();
                })
                .distinct()
                .collect(Collectors.toList());

        List<String> availableDates = new ArrayList<>();
        List<String> unavailableDates = new ArrayList<>();
        LocalDate cursor = fromDate;
        while (!cursor.isAfter(toDate)) {
            if (blockedDates.contains(cursor) || bookedDates.contains(cursor)) {
                unavailableDates.add(cursor.format(DATE_FMT));
            } else {
                availableDates.add(cursor.format(DATE_FMT));
            }
            cursor = cursor.plusDays(1);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("propertyId", propertyId);
        result.put("availableDates", availableDates);
        result.put("unavailableDates", unavailableDates);
        result.put("minStay", 1);
        result.put("maxStay", 30);
        return result;
    }

    // ==================== Concierge ====================

    public List<ConciergeRequestResponse> listConciergeRequests(User user) {
        Long tenantId = getTenantId(user);
        return conciergeRequestRepository.findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId).stream()
                .map(this::toConciergeResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ConciergeRequestResponse createConciergeRequest(User user, ConciergeCreateRequest request) {
        Long tenantId = getTenantId(user);

        Booking booking = null;
        if (request.getBookingId() != null && !request.getBookingId().isBlank()) {
            booking = bookingRepository.findById(parseId(request.getBookingId(), "Booking")).orElse(null);
            if (booking != null && (!booking.getUser().getId().equals(user.getId()) || !booking.getSuperAdminId().equals(tenantId))) {
                throw new ResourceNotFoundException("Booking with ID " + request.getBookingId() + " not found.");
            }
        }

        ConciergeRequest.RequestType requestType;
        try {
            requestType = ConciergeRequest.RequestType.valueOf(
                    request.getRequestType() != null ? request.getRequestType().toUpperCase() : "OTHER");
        } catch (IllegalArgumentException e) {
            requestType = ConciergeRequest.RequestType.OTHER;
        }

        LocalDateTime preferredDateTime = null;
        if (request.getPreferredDateTime() != null && !request.getPreferredDateTime().isBlank()) {
            try {
                preferredDateTime = LocalDateTime.parse(request.getPreferredDateTime(), ISO_FMT);
            } catch (Exception ignored) {
            }
        }

        ConciergeRequest entity = ConciergeRequest.builder()
                .user(user)
                .booking(booking)
                .requestType(requestType)
                .description(request.getDescription())
                .status(ConciergeRequest.RequestStatus.PENDING)
                .preferredDateTime(preferredDateTime)
                .superAdminId(tenantId)
                .build();

        entity = conciergeRequestRepository.save(entity);
        return toConciergeResponse(entity);
    }

    // ==================== Invoices ====================

    public List<InvoiceResponse> listInvoices(User user, String status, int page, int pageSize) {
        Long tenantId = getTenantId(user);
        return invoiceRepository.findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId).stream()
                .filter(inv -> status == null || inv.getStatus().name().equalsIgnoreCase(status))
                .skip((long) (page - 1) * pageSize)
                .limit(pageSize)
                .map(this::toInvoiceResponse)
                .collect(Collectors.toList());
    }

    public InvoiceResponse getInvoice(String id, User user) {
        Long tenantId = getTenantId(user);
        Invoice invoice = invoiceRepository.findById(parseId(id, "Invoice"))
                .orElseThrow(() -> new ResourceNotFoundException("Invoice with ID " + id + " not found."));
        if (!invoice.getSuperAdminId().equals(tenantId)) {
            throw new ResourceNotFoundException("Invoice with ID " + id + " not found.");
        }
        return toInvoiceResponse(invoice);
    }
}