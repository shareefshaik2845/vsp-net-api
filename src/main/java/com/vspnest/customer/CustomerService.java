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

    private PropertyListItem toListItem(Property p, String userId) {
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
                .isSaved(userId != null && favoriteRepository.existsByUserIdAndPropertyId(parseId(userId, "User"), p.getId()))
                .build();
    }

    private PropertyDetailResponse toDetailResponse(Property p, String userId) {
        List<String> rules = parseRules(p.getHouseRules());
        List<CouponSummary> availableCoupons = couponRepository.findByIsActive(true).stream()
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
                .isSaved(userId != null && favoriteRepository.existsByUserIdAndPropertyId(parseId(userId, "User"), p.getId()))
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
        String couponCode = null;
        if (b.getCouponId() != null) {
            couponCode = couponRepository.findById(b.getCouponId()).map(Coupon::getCode).orElse(null);
        }
        String paymentStatus = paymentRepository.findByBookingId(b.getId()).stream()
                .max(Comparator.comparing(Payment::getCreatedAt))
                .map(p -> p.getPaymentStatus().name())
                .orElse("PENDING");

        return BookingResponse.builder()
                .id(String.valueOf(b.getId()))
                .propertyId(String.valueOf(property.getId()))
                .propertyName(property.getName())
                .propertyImage(primaryImage(property))
                .checkInDate(b.getCheckInDate() != null ? b.getCheckInDate().format(DATE_FMT) : null)
                .checkOutDate(b.getCheckOutDate() != null ? b.getCheckOutDate().format(DATE_FMT) : null)
                .guestsCount(b.getGuestsCount())
                .totalAmount(b.getTotalAmount())
                .status(b.getStatus().name())
                .specialRequests(b.getSpecialRequests())
                .discountAmount(b.getDiscountAmount())
                .couponCode(couponCode)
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
                .requestType(c.getRequestType().name().toLowerCase())
                .description(c.getDescription())
                .status(c.getStatus().name().toLowerCase())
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

    public List<PropertyListItem> listProperties(String userId, String search, String state, String city, String category) {
        return propertyRepository.findByIsActiveTrue().stream()
                .filter(p -> search == null || search.isEmpty()
                        || p.getName().toLowerCase().contains(search.toLowerCase())
                        || (p.getLocation() != null && p.getLocation().toLowerCase().contains(search.toLowerCase())))
                .filter(p -> state == null || state.isEmpty() || state.equals(p.getState()))
                .filter(p -> city == null || city.isEmpty() || city.equals(p.getCity()))
                .filter(p -> category == null || category.isEmpty() || category.equals(p.getCategory()))
                .map(p -> toListItem(p, userId))
                .collect(Collectors.toList());
    }

    public PropertyDetailResponse getPropertyDetail(String id, String userId) {
        Property property = propertyRepository.findById(parseId(id, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + id + " not found."));
        return toDetailResponse(property, userId);
    }

    // ==================== Coupons ====================

    public List<CouponSummary> listCoupons() {
        return couponRepository.findByIsActive(true).stream()
                .map(this::toCouponSummary)
                .collect(Collectors.toList());
    }

    public CouponValidateResponse validateCoupon(CouponValidateRequest request) {
        Optional<Coupon> couponOpt = couponRepository.findByCode(request.getCode());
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
    public BookingResponse createBooking(String userId, BookingCreateRequest request) {
        User user = requireUser(userId);
        Property property = propertyRepository.findById(parseId(request.getPropertyId(), "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + request.getPropertyId() + " not found."));

        if (request.getCheckInDate() == null || request.getCheckOutDate() == null) {
            throw new BadRequestException("Check-in and check-out dates are required.");
        }

        LocalDate checkIn = LocalDate.parse(request.getCheckInDate(), DATE_FMT);
        LocalDate checkOut = LocalDate.parse(request.getCheckOutDate(), DATE_FMT);

        if (!checkOut.isAfter(checkIn)) {
            throw new BadRequestException("Check-out date must be after check-in date.");
        }

        List<Booking> overlapping = bookingRepository.findOverlappingBookings(property.getId(), checkIn, checkOut);
        if (!overlapping.isEmpty()) {
            throw new BadRequestException("Selected dates are not available. The property is booked or blocked during this period.");
        }
        List<CalendarBlock> overlappingBlocks = calendarBlockRepository.findOverlappingBlocks(property.getId(), checkIn, checkOut);
        if (!overlappingBlocks.isEmpty()) {
            throw new BadRequestException("Selected dates are not available. The property is booked or blocked during this period.");
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        LocalDate cursor = checkIn;
        while (cursor.isBefore(checkOut)) {
            boolean isWeekend = cursor.getDayOfWeek() == DayOfWeek.FRIDAY || cursor.getDayOfWeek() == DayOfWeek.SATURDAY;
            BigDecimal nightPrice = isWeekend ? property.getBasePriceWeekend() : property.getBasePriceWeekday();
            if (nightPrice == null) nightPrice = property.getPricePerNight();
            totalAmount = totalAmount.add(nightPrice);
            cursor = cursor.plusDays(1);
        }

        BigDecimal discountAmount = BigDecimal.ZERO;
        Long couponId = null;
        String couponCode = request.getCouponCode();
        if (couponCode != null && !couponCode.isEmpty()) {
            Optional<Coupon> couponOpt = couponRepository.findByCode(couponCode);
            if (couponOpt.isPresent()) {
                Coupon coupon = couponOpt.get();
                if (Boolean.TRUE.equals(coupon.getIsActive())
                        && (coupon.getMinBookingAmount() == null || totalAmount.compareTo(coupon.getMinBookingAmount()) >= 0)) {
                    discountAmount = computeDiscount(coupon, totalAmount);
                    couponId = coupon.getId();
                }
            }
        }

        Booking booking = Booking.builder()
                .user(user)
                .property(property)
                .checkInDate(checkIn)
                .checkOutDate(checkOut)
                .guestsCount(request.getGuestsCount())
                .totalAmount(totalAmount.subtract(discountAmount))
                .status(Booking.BookingStatus.CONFIRMED)
                .specialRequests(request.getSpecialRequests())
                .couponId(couponId)
                .discountAmount(discountAmount)
                .build();

        booking = bookingRepository.save(booking);
        return toBookingResponse(booking);
    }

    public Map<String, Object> listMyBookings(String userId, String status, int page, int pageSize) {
        User user = requireUser(userId);
        List<BookingResponse> filtered = bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toBookingResponse)
                .filter(b -> status == null || status.isEmpty() || status.equalsIgnoreCase(b.getStatus()))
                .collect(Collectors.toList());

        int total = filtered.size();
        int totalPages = (int) Math.ceil((double) total / pageSize);
        int fromIndex = (page - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);
        List<BookingResponse> pageItems = fromIndex >= total ? Collections.emptyList() : filtered.subList(fromIndex, toIndex);

        Map<String, Object> result = new HashMap<>();
        result.put("bookings", pageItems);
        result.put("total", total);
        result.put("page", page);
        result.put("pageSize", pageSize);
        result.put("totalPages", totalPages);
        return result;
    }

    public BookingResponse getBooking(String id) {
        Booking booking = bookingRepository.findById(parseId(id, "Booking"))
                .orElseThrow(() -> new ResourceNotFoundException("Booking with ID " + id + " not found."));
        return toBookingResponse(booking);
    }

    @Transactional
    public Map<String, Object> cancelBooking(String id, CancelBookingRequest request) {
        Booking booking = bookingRepository.findById(parseId(id, "Booking"))
                .orElseThrow(() -> new ResourceNotFoundException("Booking with ID " + id + " not found."));

        if (booking.getStatus() == Booking.BookingStatus.CANCELLED) {
            throw new BadRequestException("Booking " + id + " is already cancelled.");
        }

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        BigDecimal refundAmount = booking.getTotalAmount();
        String now = LocalDateTime.now().format(ISO_FMT);

        List<Payment> payments = paymentRepository.findByBookingId(booking.getId());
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

    public PaymentResponse getPaymentForBooking(String bookingId) {
        Long id = parseId(bookingId, "Booking");
        Payment payment = paymentRepository.findByBookingId(id).stream()
                .max(Comparator.comparing(Payment::getCreatedAt))
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for booking " + bookingId + "."));
        return toPaymentResponse(payment);
    }

    @Transactional
    public Map<String, Object> processPayment(String bookingId, String paymentMethod) {
        Booking booking = bookingRepository.findById(parseId(bookingId, "Booking"))
                .orElseThrow(() -> new ResourceNotFoundException("Booking with ID " + bookingId + " not found."));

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

    public List<FavoriteResponse> listFavorites(String userId) {
        User user = requireUser(userId);
        return favoriteRepository.findByUserId(user.getId()).stream()
                .map(this::toFavoriteResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> addFavorite(String userId, String propertyId) {
        User user = requireUser(userId);
        Property property = propertyRepository.findById(parseId(propertyId, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + propertyId + " not found."));

        if (favoriteRepository.existsByUserIdAndPropertyId(user.getId(), property.getId())) {
            throw new BadRequestException("Property is already in your favorites.");
        }

        Favorite favorite = Favorite.builder().user(user).property(property).build();
        favoriteRepository.save(favorite);

        Map<String, Object> result = new HashMap<>();
        result.put("propertyId", propertyId);
        result.put("savedAt", LocalDateTime.now().format(ISO_FMT));
        return result;
    }

    @Transactional
    public String removeFavorite(String userId, String propertyId) {
        User user = requireUser(userId);
        Property property = propertyRepository.findById(parseId(propertyId, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + propertyId + " not found."));

        if (!favoriteRepository.existsByUserIdAndPropertyId(user.getId(), property.getId())) {
            throw new ResourceNotFoundException("Favorite not found for property " + propertyId + ".");
        }
        favoriteRepository.deleteByUserIdAndPropertyId(user.getId(), property.getId());
        return property.getName();
    }

    // ==================== Profile ====================

    public UserProfileResponse getProfile(String userId) {
        User user = requireUser(userId);
        List<Booking> bookings = bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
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
                .avatar(user.getProfileImageUrl())
                .memberSince(user.getCreatedAt() != null ? user.getCreatedAt().format(ISO_FMT) : null)
                .totalBookings(bookings.size())
                .totalSpent(totalSpent)
                .build();
    }

    @Transactional
    public UserProfileResponse updateProfile(String userId, UserProfileUpdateRequest request) {
        User user = requireUser(userId);
        if (request.getName() != null) user.setName(request.getName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        userRepository.save(user);
        return getProfile(userId);
    }

    @Transactional
    public void changePassword(String userId, PasswordChangeRequest request) {
        User user = requireUser(userId);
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

    public Map<String, Object> listNotifications(String userId) {
        User user = requireUser(userId);
        List<NotificationResponse> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toNotificationResponse)
                .collect(Collectors.toList());
        long unreadCount = notificationRepository.countByUserIdAndIsReadFalse(user.getId());

        Map<String, Object> result = new HashMap<>();
        result.put("notifications", notifications);
        result.put("unreadCount", (int) unreadCount);
        return result;
    }

    @Transactional
    public List<NotificationResponse> markNotificationsRead(String userId) {
        User user = requireUser(userId);
        List<Notification> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        notifications.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(notifications);
        return notifications.stream().map(this::toNotificationResponse).collect(Collectors.toList());
    }

    // ==================== Calendar ====================

    public CalendarResponse getCalendar(String propertyId, int month, int year) {
        Property property = propertyRepository.findById(parseId(propertyId, "Property"))
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + propertyId + " not found."));

        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

        List<Booking> overlappingBookings = bookingRepository.findOverlappingBookings(property.getId(), start, end);
        List<CalendarBlock> overlappingBlocks = calendarBlockRepository.findOverlappingBlocks(property.getId(), start, end);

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

    private static final Integer APP_SETTINGS_ID = 1;

    public PricingTaxRateResponse getTaxRate() {
        AppSettings settings = appSettingsRepository.findById(APP_SETTINGS_ID)
                .orElseThrow(() -> new IllegalStateException("AppSettings singleton row (id=1) not found."));
        return PricingTaxRateResponse.builder()
                .taxRate(settings.getTaxRate() != null ? settings.getTaxRate().intValue() : 18)
                .taxLabel("GST")
                .currency(settings.getDefaultCurrency() != null ? settings.getDefaultCurrency() : "INR")
                .build();
    }

    public PricingDepositRateResponse getDepositRate() {
        AppSettings settings = appSettingsRepository.findById(APP_SETTINGS_ID)
                .orElseThrow(() -> new IllegalStateException("AppSettings singleton row (id=1) not found."));
        return PricingDepositRateResponse.builder()
                .depositRate(settings.getDepositRate() != null ? settings.getDepositRate().intValue() : 30)
                .depositLabel("Advance Booking Deposit")
                .build();
    }

    public List<Map<String, Object>> getSeasonalRules(String propertyId) {
        List<PricingRule> rules;
        if (propertyId != null && !propertyId.isBlank()) {
            rules = pricingRuleRepository.findByPropertyId(parseId(propertyId, "Property"));
        } else {
            rules = pricingRuleRepository.findAll();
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

    public Map<String, Object> getStats(String userId) {
        User user = requireUser(userId);
        List<Booking> userBookings = bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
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
        stats.put("favoritesCount", favoriteRepository.findByUserId(user.getId()).size());
        return stats;
    }

    // ==================== Calendar Blocks ====================

    public List<Map<String, Object>> getCalendarBlocks(String propertyId, String from, String to) {
        Long propId = parseId(propertyId, "Property");
        List<CalendarBlock> blocks;
        if (from != null && to != null) {
            LocalDate fromDate = LocalDate.parse(from);
            LocalDate toDate = LocalDate.parse(to);
            blocks = calendarBlockRepository.findOverlappingBlocks(propId, fromDate, toDate);
        } else {
            blocks = calendarBlockRepository.findByPropertyIdOrderByStartDateAsc(propId);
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

    public Map<String, Object> getAvailability(String propertyId, String from, String to) {
        Long propId = parseId(propertyId, "Property");
        LocalDate fromDate = LocalDate.parse(from);
        LocalDate toDate = LocalDate.parse(to);

        List<LocalDate> blockedDates = calendarBlockRepository.findOverlappingBlocks(propId, fromDate, toDate)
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

        List<LocalDate> bookedDates = bookingRepository.findOverlappingBookings(propId, fromDate, toDate)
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

    public List<ConciergeRequestResponse> listConciergeRequests(String userId) {
        User user = requireUser(userId);
        return conciergeRequestRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toConciergeResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ConciergeRequestResponse createConciergeRequest(String userId, ConciergeCreateRequest request) {
        User user = requireUser(userId);

        Booking booking = null;
        if (request.getBookingId() != null && !request.getBookingId().isBlank()) {
            booking = bookingRepository.findById(parseId(request.getBookingId(), "Booking")).orElse(null);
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
                // leave null if unparsable
            }
        }

        ConciergeRequest entity = ConciergeRequest.builder()
                .user(user)
                .booking(booking)
                .requestType(requestType)
                .description(request.getDescription())
                .status(ConciergeRequest.RequestStatus.PENDING)
                .preferredDateTime(preferredDateTime)
                .build();

        entity = conciergeRequestRepository.save(entity);
        return toConciergeResponse(entity);
    }

    // ==================== Invoices ====================

    public List<InvoiceResponse> listInvoices(String userId) {
        User user = requireUser(userId);
        return invoiceRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toInvoiceResponse)
                .collect(Collectors.toList());
    }

    public InvoiceResponse getInvoice(String id) {
        Invoice invoice = invoiceRepository.findById(parseId(id, "Invoice"))
                .orElseThrow(() -> new ResourceNotFoundException("Invoice with ID " + id + " not found."));
        return toInvoiceResponse(invoice);
    }
}
