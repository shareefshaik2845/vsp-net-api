package com.vspnest.accountant;

import com.vspnest.accountant.dto.*;
import com.vspnest.booking.Booking;
import com.vspnest.booking.BookingRepository;
import com.vspnest.common.exception.ResourceNotFoundException;
import com.vspnest.notification.Notification;
import com.vspnest.notification.NotificationRepository;
import com.vspnest.payment.Invoice;
import com.vspnest.payment.InvoiceRepository;
import com.vspnest.payment.Payment;
import com.vspnest.payment.PaymentRepository;
import com.vspnest.payment.Refund;
import com.vspnest.payment.RefundRepository;
import com.vspnest.property.Property;
import com.vspnest.property.PropertyImage;
import com.vspnest.property.PropertyRepository;
import com.vspnest.settings.AppSettings;
import com.vspnest.settings.AppSettingsRepository;
import com.vspnest.user.User;
import com.vspnest.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccountantService {

    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final RefundRepository refundRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;
    private final AppSettingsRepository appSettingsRepository;

    // ==================== Tenant helpers ====================

    private Long getTenantId(User user) {
        return user.getTenantId();
    }

    // ==================== Mapping helpers ====================

    private static BigDecimal nvl(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private static String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(ISO_FMT) : null;
    }

    private static String formatDate(LocalDate date) {
        return date != null ? date.format(DATE_FMT) : null;
    }

    private Long parseId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException e) {
            throw new ResourceNotFoundException("Invalid ID: " + id);
        }
    }

    private Payment latestPaymentForBooking(Long bookingId, Long tenantId) {
        return paymentRepository.findByBookingIdAndSuperAdminId(bookingId, tenantId).stream()
                .filter(p -> p.getUser() != null && tenantId.equals(p.getUser().getTenantId()))
                .max(Comparator.comparing(Payment::getCreatedAt))
                .orElse(null);
    }

    private Refund latestRefundForBooking(Long bookingId, Long tenantId) {
        return refundRepository.findByBookingIdAndSuperAdminId(bookingId, tenantId).stream()
                .max(Comparator.comparing(Refund::getCreatedAt))
                .orElse(null);
    }

    private BookingFinancialResponse mapBooking(Booking booking, Long tenantId) {
        Payment payment = latestPaymentForBooking(booking.getId(), tenantId);
        Refund refund = latestRefundForBooking(booking.getId(), tenantId);
        BigDecimal discount = nvl(booking.getDiscountAmount());
        BigDecimal net = booking.getTotalAmount().subtract(discount);

        return BookingFinancialResponse.builder()
                .id(String.valueOf(booking.getId()))
                .propertyId(booking.getProperty() != null ? String.valueOf(booking.getProperty().getId()) : null)
                .propertyName(booking.getProperty() != null ? booking.getProperty().getName() : null)
                .guestName(booking.getUser() != null ? booking.getUser().getName() : null)
                .guestEmail(booking.getUser() != null ? booking.getUser().getEmail() : null)
                .checkInDate(formatDate(booking.getCheckInDate()))
                .checkOutDate(formatDate(booking.getCheckOutDate()))
                .totalAmount(booking.getTotalAmount())
                .discountAmount(discount)
                .netAmount(net)
                .paymentStatus(payment != null ? payment.getPaymentStatus().name() : null)
                .refundStatus(refund != null ? refund.getStatus().name() : null)
                .createdAt(formatDateTime(booking.getCreatedAt()))
                .build();
    }

    private InvoiceResponse mapInvoice(Invoice invoice) {
        User guest = invoice.getUser() != null
                ? invoice.getUser()
                : (invoice.getBooking() != null ? invoice.getBooking().getUser() : null);

        return InvoiceResponse.builder()
                .id(String.valueOf(invoice.getId()))
                .invoiceNumber(invoice.getInvoiceNumber())
                .bookingId(invoice.getBooking() != null ? String.valueOf(invoice.getBooking().getId()) : null)
                .guestName(guest != null ? guest.getName() : null)
                .subtotal(invoice.getSubtotal())
                .taxAmount(invoice.getTaxAmount())
                .discountAmount(invoice.getDiscountAmount())
                .totalAmount(invoice.getTotalAmount())
                .status(invoice.getStatus().name())
                .dueDate(formatDate(invoice.getDueDate()))
                .paidAt(formatDateTime(invoice.getPaidAt()))
                .createdAt(formatDateTime(invoice.getCreatedAt()))
                .build();
    }

    private RefundResponse mapRefund(Refund refund) {
        return RefundResponse.builder()
                .id(String.valueOf(refund.getId()))
                .bookingId(refund.getBooking() != null ? String.valueOf(refund.getBooking().getId()) : null)
                .guestName(refund.getUser() != null ? refund.getUser().getName() : null)
                .amount(refund.getAmount())
                .reason(refund.getReason())
                .status(refund.getStatus().name())
                .processedBy(refund.getProcessedBy() != null ? refund.getProcessedBy().getName() : null)
                .processedAt(formatDateTime(refund.getProcessedAt()))
                .createdAt(formatDateTime(refund.getCreatedAt()))
                .build();
    }

    private NotificationItem mapNotification(Notification notification) {
        return NotificationItem.builder()
                .id(String.valueOf(notification.getId()))
                .title(notification.getTitle())
                .message(notification.getMessage())
                .type(notification.getType().name())
                .read(notification.getIsRead())
                .timestamp(formatDateTime(notification.getCreatedAt()))
                .build();
    }

    private DashboardResponse.TransactionItem mapTransaction(Payment payment) {
        Booking booking = payment.getBooking();
        return DashboardResponse.TransactionItem.builder()
                .id("TXN-" + payment.getId())
                .bookingId(booking != null ? String.valueOf(booking.getId()) : null)
                .guestName(booking != null && booking.getUser() != null ? booking.getUser().getName() : null)
                .propertyName(booking != null && booking.getProperty() != null ? booking.getProperty().getName() : null)
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getPaymentStatus().name())
                .paidAt(formatDateTime(payment.getPaidAt()))
                .build();
    }

    private BigDecimal sumForMonth(List<Payment> payments, YearMonth month) {
        return payments.stream()
                .filter(p -> p.getPaidAt() != null && YearMonth.from(p.getPaidAt()).equals(month))
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<DashboardResponse.MonthlyRevenueItem> buildMonthlyRevenue(List<Payment> completedPayments) {
        List<DashboardResponse.MonthlyRevenueItem> result = new ArrayList<>();
        YearMonth current = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth month = current.minusMonths(i);
            BigDecimal revenue = sumForMonth(completedPayments, month);
            long bookingCount = completedPayments.stream()
                    .filter(p -> p.getPaidAt() != null && YearMonth.from(p.getPaidAt()).equals(month))
                    .map(p -> p.getBooking() != null ? p.getBooking().getId() : null)
                    .filter(Objects::nonNull)
                    .distinct()
                    .count();
            result.add(DashboardResponse.MonthlyRevenueItem.builder()
                    .month(month.getMonthValue())
                    .year(month.getYear())
                    .revenue(revenue)
                    .bookingCount((int) bookingCount)
                    .build());
        }
        return result;
    }

    // ==================== Dashboard ====================

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(User user) {
        Long tenantId = getTenantId(user);

        List<Payment> completedPayments = paymentRepository.findByPaymentStatusAndSuperAdminId(
                Payment.PaymentStatus.COMPLETED, tenantId);

        BigDecimal totalRevenue = completedPayments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Refund> pendingRefunds = refundRepository.findByStatusAndSuperAdminId(
                Refund.RefundStatus.PENDING, tenantId);

        BigDecimal pendingPayouts = pendingRefunds.stream()
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        YearMonth currentMonth = YearMonth.now();
        YearMonth lastMonth = currentMonth.minusMonths(1);

        BigDecimal revenueThisMonth = sumForMonth(completedPayments, currentMonth);
        BigDecimal revenueLastMonth = sumForMonth(completedPayments, lastMonth);

        List<DashboardResponse.TransactionItem> recentTransactions = completedPayments.stream()
                .filter(p -> p.getPaidAt() != null)
                .sorted(Comparator.comparing(Payment::getPaidAt).reversed())
                .limit(5)
                .map(this::mapTransaction)
                .collect(Collectors.toList());

        return DashboardResponse.builder()
                .totalRevenue(totalRevenue)
                .pendingPayouts(pendingPayouts)
                .completedTransactions(completedPayments.size())
                .pendingRefunds(pendingRefunds.size())
                .revenueThisMonth(revenueThisMonth)
                .revenueLastMonth(revenueLastMonth)
                .monthlyRevenue(buildMonthlyRevenue(completedPayments))
                .recentTransactions(recentTransactions)
                .build();
    }

    // ==================== Properties ====================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getProperties(User user) {
        Long tenantId = getTenantId(user);

        Long activePropertyId = appSettingsRepository.findById(1)
                .map(AppSettings::getActiveProperty)
                .map(Property::getId)
                .orElse(null);

        return propertyRepository.findByIsActiveTrueAndSuperAdminId(tenantId).stream()
                .filter(p -> tenantId.equals(p.getSuperAdminId()))
                .map(p -> {
                    String image = null;
                    if (p.getImages() != null && !p.getImages().isEmpty()) {
                        image = p.getImages().stream()
                                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                                .map(PropertyImage::getImageUrl)
                                .findFirst()
                                .orElseGet(() -> p.getImages().get(0).getImageUrl());
                    }
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", String.valueOf(p.getId()));
                    m.put("name", p.getName());
                    m.put("location", p.getLocation());
                    m.put("image", image);
                    m.put("isActive", Boolean.TRUE.equals(p.getIsActive()));
                    m.put("currentProperty", activePropertyId != null && activePropertyId.equals(p.getId()));
                    return m;
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public void activateProperty(User user, String id) {
        Long tenantId = getTenantId(user);
        Long propId = parseId(id);
        Property property = propertyRepository.findById(propId)
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + id + " not found."));
        if (!tenantId.equals(property.getSuperAdminId())) {
            throw new ResourceNotFoundException("Property with ID " + id + " not found.");
        }
        AppSettings settings = appSettingsRepository.findById(1)
                .orElseThrow(() -> new ResourceNotFoundException("AppSettings not found."));
        settings.setActiveProperty(property);
        appSettingsRepository.save(settings);
    }

    // ==================== Bookings ====================

    @Transactional(readOnly = true)
    public Map<String, Object> getBookings(User user, String paymentStatus, String refundStatus, String search, int page, int pageSize) {
        Long tenantId = getTenantId(user);

        List<BookingFinancialResponse> filtered = bookingRepository.findBySuperAdminId(tenantId).stream()
                .map(b -> mapBooking(b, tenantId))
                .filter(b -> paymentStatus == null || paymentStatus.equalsIgnoreCase(b.getPaymentStatus()))
                .filter(b -> refundStatus == null || refundStatus.equalsIgnoreCase(b.getRefundStatus()))
                .filter(b -> search == null || search.isEmpty()
                        || (b.getGuestName() != null && b.getGuestName().toLowerCase().contains(search.toLowerCase()))
                        || (b.getGuestEmail() != null && b.getGuestEmail().toLowerCase().contains(search.toLowerCase()))
                        || (b.getPropertyName() != null && b.getPropertyName().toLowerCase().contains(search.toLowerCase())))
                .collect(Collectors.toList());

        int total = filtered.size();
        int fromIndex = (page - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        Page<BookingFinancialResponse> bookingPage = new PageImpl<>(
            fromIndex >= total ? Collections.emptyList() : filtered.subList(fromIndex, toIndex),
            PageRequest.of(page - 1, pageSize),
            total
        );

        Map<String, Object> pagination = new HashMap<>();
        pagination.put("total", (int) bookingPage.getTotalElements());
        pagination.put("page", page);
        pagination.put("pageSize", pageSize);
        pagination.put("totalPages", bookingPage.getTotalPages());

        Map<String, Object> result = new HashMap<>();
        result.put("bookings", bookingPage.getContent());
        result.put("pagination", pagination);
        return result;
    }

    @Transactional(readOnly = true)
    public BookingFinancialResponse getBooking(User user, String id) {
        Long tenantId = getTenantId(user);
        Booking booking = bookingRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Booking with ID " + id + " not found."));
        if (booking.getProperty() == null || !tenantId.equals(booking.getProperty().getSuperAdminId())) {
            throw new ResourceNotFoundException("Booking with ID " + id + " not found.");
        }
        return mapBooking(booking, tenantId);
    }

    // ==================== Invoices ====================

    @Transactional(readOnly = true)
    public Map<String, Object> getInvoices(User user, String status, String search, int page, int pageSize) {
        Long tenantId = getTenantId(user);

        List<InvoiceResponse> filtered = invoiceRepository.findBySuperAdminIdOrderByCreatedAtDesc(tenantId).stream()
                .map(this::mapInvoice)
                .filter(inv -> status == null || status.equalsIgnoreCase(inv.getStatus()))
                .filter(inv -> search == null || search.isEmpty()
                        || (inv.getGuestName() != null && inv.getGuestName().toLowerCase().contains(search.toLowerCase()))
                        || (inv.getInvoiceNumber() != null && inv.getInvoiceNumber().toLowerCase().contains(search.toLowerCase())))
                .collect(Collectors.toList());

        int total = filtered.size();
        int fromIndex = (page - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);

        Page<InvoiceResponse> invoicePage = new PageImpl<>(
            fromIndex >= total ? Collections.emptyList() : filtered.subList(fromIndex, toIndex),
            PageRequest.of(page - 1, pageSize),
            total
        );

        Map<String, Object> pagination = new HashMap<>();
        pagination.put("total", (int) invoicePage.getTotalElements());
        pagination.put("page", page);
        pagination.put("pageSize", pageSize);
        pagination.put("totalPages", invoicePage.getTotalPages());

        BigDecimal totalInvoiced = filtered.stream()
                .map(InvoiceResponse::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalInvoiced", totalInvoiced);

        Map<String, Object> result = new HashMap<>();
        result.put("invoices", invoicePage.getContent());
        result.put("pagination", pagination);
        result.put("summary", summary);
        return result;
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(User user, String id) {
        Long tenantId = getTenantId(user);
        Invoice invoice = invoiceRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Invoice with ID " + id + " not found."));
        if (invoice.getUser() == null || !tenantId.equals(invoice.getUser().getTenantId())) {
            throw new ResourceNotFoundException("Invoice with ID " + id + " not found.");
        }
        return mapInvoice(invoice);
    }

    @Transactional
    public InvoiceResponse updateInvoice(User user, String id, InvoiceUpdateRequest request) {
        Long tenantId = getTenantId(user);
        Invoice invoice = invoiceRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Invoice with ID " + id + " not found."));
        if (invoice.getUser() == null || !tenantId.equals(invoice.getUser().getTenantId())) {
            throw new ResourceNotFoundException("Invoice with ID " + id + " not found.");
        }

        if (request.getStatus() != null) {
            invoice.setStatus(Invoice.InvoiceStatus.valueOf(request.getStatus().toUpperCase()));
        }
        if (request.getNotes() != null) {
            invoice.setNotes(request.getNotes());
        }

        invoice = invoiceRepository.save(invoice);
        return mapInvoice(invoice);
    }

    // ==================== Refunds ====================

    @Transactional(readOnly = true)
    public Map<String, Object> getRefunds(User user) {
        Long tenantId = getTenantId(user);

        List<Refund> tenantRefunds = refundRepository.findBySuperAdminId(tenantId);

        List<RefundResponse> allRefunds = tenantRefunds.stream()
                .map(this::mapRefund)
                .collect(Collectors.toList());

        long pendingCount = tenantRefunds.stream()
                .filter(r -> r.getStatus() == Refund.RefundStatus.PENDING)
                .count();

        BigDecimal totalObligation = tenantRefunds.stream()
                .filter(r -> r.getStatus() == Refund.RefundStatus.PENDING)
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> result = new HashMap<>();
        result.put("refunds", allRefunds);
        result.put("totalPendingRefunds", (int) pendingCount);
        result.put("totalRefundObligation", totalObligation);
        return result;
    }

    @Transactional
    public Map<String, Object> processRefund(User user, String id) {
        Long tenantId = getTenantId(user);

        Refund refund = refundRepository.findById(parseId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Refund with ID " + id + " not found."));

        if (refund.getUser() == null || !tenantId.equals(refund.getUser().getTenantId())) {
            throw new ResourceNotFoundException("Refund with ID " + id + " not found.");
        }

        if (refund.getStatus() != Refund.RefundStatus.PENDING) {
            throw new IllegalStateException("REFUND_ALREADY_PROCESSED");
        }

        LocalDateTime now = LocalDateTime.now();
        refund.setStatus(Refund.RefundStatus.PROCESSED);
        refund.setProcessedAt(now);
        refund.setProcessedBy(user);
        refund = refundRepository.save(refund);

        Booking booking = refund.getBooking();
        String bookingIdStr = booking != null ? String.valueOf(booking.getId()) : null;

        if (booking != null) {
            Payment latestPayment = latestPaymentForBooking(booking.getId(), tenantId);
            if (latestPayment != null) {
                latestPayment.setPaymentStatus(Payment.PaymentStatus.REFUNDED);
                paymentRepository.save(latestPayment);
            } else {
                Payment refundPayment = Payment.builder()
                        .booking(booking)
                        .user(refund.getUser())
                        .amount(refund.getAmount())
                        .paymentMethod("refund")
                        .paymentStatus(Payment.PaymentStatus.REFUNDED)
                        .paidAt(now)
                        .build();
                paymentRepository.save(refundPayment);
            }
        }

        String nowStr = now.format(ISO_FMT);

        Map<String, Object> processed = new HashMap<>();
        processed.put("bookingId", bookingIdStr);
        processed.put("refundAmount", refund.getAmount());
        processed.put("paymentStatus", Payment.PaymentStatus.REFUNDED.name());
        processed.put("processedAt", nowStr);
        processed.put("processedBy", user.getName());

        Map<String, Object> result = new HashMap<>();
        result.put("processed", processed);
        result.put("message", "Processed refund obligation for " + bookingIdStr + ". \u20b9"
                + String.format("%,.0f", refund.getAmount()) + " refunded to guest.");
        return result;
    }

    // ==================== Export ====================

    @Transactional(readOnly = true)
    public ExportResponse exportReport(User user, String format, String from, String to) {
        Long tenantId = getTenantId(user);

        long recordCount = bookingRepository.countBySuperAdminId(tenantId);

        return ExportResponse.builder()
                .downloadUrl("https://api.vspnest.com/exports/accountant/ledger-" + from + "-to-" + to + "." + format)
                .format(format)
                .generatedAt(LocalDateTime.now().format(ISO_FMT))
                .recordCount((int) recordCount)
                .build();
    }

    // ==================== Ledger Reports ====================

    @Transactional(readOnly = true)
    public Map<String, Object> generateLedgerReport(User user, String format, String propertyId, String from, String to) {
        Long tenantId = getTenantId(user);

        List<BookingFinancialResponse> bookings = bookingRepository.findBySuperAdminId(tenantId).stream()
                .map(b -> mapBooking(b, tenantId))
                .filter(b -> propertyId == null || propertyId.equals(b.getPropertyId()))
                .filter(b -> from == null || (b.getCheckInDate() != null && b.getCheckInDate().compareTo(from) >= 0))
                .filter(b -> to == null || (b.getCheckOutDate() != null && b.getCheckOutDate().compareTo(to) <= 0))
                .collect(Collectors.toList());

        BigDecimal totalRevenue = bookings.stream()
                .map(b -> nvl(b.getNetAmount() != null ? b.getNetAmount() : BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> report = new HashMap<>();
        report.put("format", format);
        report.put("generatedAt", LocalDateTime.now().format(ISO_FMT));
        report.put("recordCount", bookings.size());
        report.put("totalRevenue", totalRevenue);
        report.put("bookings", bookings);
        report.put("downloadUrl", "https://api.vspnest.com/exports/accountant/ledger." + format);
        return report;
    }

    // ==================== Notifications ====================

    @Transactional(readOnly = true)
    public Map<String, Object> getNotifications(User user) {
        Long tenantId = getTenantId(user);

        List<NotificationItem> notifications = notificationRepository
                .findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId).stream()
                .map(this::mapNotification)
                .collect(Collectors.toList());

        long unreadCount = notificationRepository
                .findByUserIdAndIsReadFalseAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId).size();

        Map<String, Object> result = new HashMap<>();
        result.put("notifications", notifications);
        result.put("unreadCount", (int) unreadCount);
        return result;
    }

    @Transactional
    public void markAllNotificationsRead(User user) {
        Long tenantId = getTenantId(user);

        List<Notification> notifications = notificationRepository
                .findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(user.getId(), tenantId);

        for (Notification notification : notifications) {
            notification.setIsRead(true);
        }
        notificationRepository.saveAll(notifications);
    }
}
