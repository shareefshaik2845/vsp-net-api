package com.vspnest.customer;

import com.vspnest.booking.Booking;
import com.vspnest.booking.BookingRepository;
import com.vspnest.booking.CalendarBlockRepository;
import com.vspnest.common.exception.ResourceNotFoundException;
import com.vspnest.concierge.ConciergeRequestRepository;
import com.vspnest.coupon.Coupon;
import com.vspnest.coupon.CouponRepository;
import com.vspnest.customer.dto.BookingResponse;
import com.vspnest.notification.Notification;
import com.vspnest.notification.NotificationRepository;
import com.vspnest.payment.InvoiceRepository;
import com.vspnest.payment.Payment;
import com.vspnest.payment.PaymentRepository;
import com.vspnest.payment.RefundRepository;
import com.vspnest.pricing.PricingRuleRepository;
import com.vspnest.property.FavoriteRepository;
import com.vspnest.property.Property;
import com.vspnest.property.PropertyImage;
import com.vspnest.property.PropertyRepository;
import com.vspnest.settings.AppSettingsRepository;
import com.vspnest.user.Role;
import com.vspnest.user.User;
import com.vspnest.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock private PropertyRepository propertyRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private FavoriteRepository favoriteRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private ConciergeRequestRepository conciergeRequestRepository;
    @Mock private InvoiceRepository invoiceRepository;
    @Mock private RefundRepository refundRepository;
    @Mock private CouponRepository couponRepository;
    @Mock private CalendarBlockRepository calendarBlockRepository;
    @Mock private PricingRuleRepository pricingRuleRepository;
    @Mock private AppSettingsRepository appSettingsRepository;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;

    private CustomerService service;
    private User testUser;
    private Property testProperty;
    private Booking testBooking;

    @BeforeEach
    void setUp() {
        service = new CustomerService(
            propertyRepository, bookingRepository, paymentRepository,
            favoriteRepository, notificationRepository, conciergeRequestRepository,
            invoiceRepository, refundRepository, couponRepository,
            calendarBlockRepository, pricingRuleRepository,
            appSettingsRepository, userRepository, passwordEncoder
        );

        testUser = User.builder()
            .id(1L)
            .name("John Doe")
            .email("john@test.com")
            .phone("+1234567890")
            .role(Role.CUSTOMER)
            .isActive(true)
            .superAdminId(1L)
            .build();

        testProperty = Property.builder()
            .id(1L)
            .name("Test Villa")
            .basePriceWeekday(BigDecimal.valueOf(200))
            .basePriceWeekend(BigDecimal.valueOf(250))
            .superAdminId(1L)
            .isActive(true)
            .build();

        testBooking = Booking.builder()
            .id(1L)
            .user(testUser)
            .property(testProperty)
            .checkInDate(LocalDate.of(2026, 7, 15))
            .checkOutDate(LocalDate.of(2026, 7, 18))
            .guestsCount(2)
            .totalAmount(BigDecimal.valueOf(600))
            .status(Booking.BookingStatus.CONFIRMED)
            .otaPlatform("AIRBNB")
            .discountAmount(BigDecimal.ZERO)
            .superAdminId(1L)
            .build();
    }

    @Test
    void getBooking_returnsBookingWithGuestFields() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(testBooking));
        when(paymentRepository.findByBookingIdAndSuperAdminId(any(), any())).thenReturn(List.of());

        BookingResponse response = service.getBooking("1", testUser);

        assertNotNull(response);
        assertEquals("John Doe", response.getGuestName());
        assertEquals("john@test.com", response.getGuestEmail());
        assertEquals("+1234567890", response.getGuestPhone());
    }

    @Test
    void getBooking_returnsBookingWithOtaPlatform() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(testBooking));
        when(paymentRepository.findByBookingIdAndSuperAdminId(any(), any())).thenReturn(List.of());

        BookingResponse response = service.getBooking("1", testUser);

        assertNotNull(response);
        assertEquals("AIRBNB", response.getOtaPlatform());
    }

    @Test
    void getBooking_returnsCorrectCheckInCheckOutDates() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(testBooking));
        when(paymentRepository.findByBookingIdAndSuperAdminId(any(), any())).thenReturn(List.of());

        BookingResponse response = service.getBooking("1", testUser);

        assertNotNull(response);
        assertEquals("2026-07-15", response.getCheckInDate());
        assertEquals("2026-07-18", response.getCheckOutDate());
    }

    @Test
    void getBooking_returnsPaymentStatus() {
        Payment payment = Payment.builder()
            .id(1L)
            .booking(testBooking)
            .user(testUser)
            .amount(BigDecimal.valueOf(600))
            .paymentMethod("credit_card")
            .paymentStatus(Payment.PaymentStatus.COMPLETED)
            .build();

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(testBooking));
        when(paymentRepository.findByBookingIdAndSuperAdminId(1L, 1L))
            .thenReturn(List.of(payment));

        BookingResponse response = service.getBooking("1", testUser);

        assertNotNull(response);
        assertEquals("COMPLETED", response.getPaymentStatus());
    }

    @Test
    void getBooking_bookingNotFound_throwsException() {
        when(bookingRepository.findById(any())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
            service.getBooking("999", testUser));
    }

    @Test
    void markNotificationRead_marksSingleNotificationAsRead() {
        Notification notification = Notification.builder()
            .id(1L)
            .user(testUser)
            .title("Test Notification")
            .message("Test message")
            .isRead(false)
            .superAdminId(1L)
            .build();

        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.markNotificationRead("1", testUser);

        assertTrue(notification.getIsRead());
        verify(notificationRepository).save(notification);
    }

    @Test
    void markNotificationRead_wrongUser_throwsException() {
        User otherUser = User.builder().id(2L).name("Other").email("other@test.com").build();
        Notification notification = Notification.builder()
            .id(1L)
            .user(testUser)
            .title("Test")
            .message("Test")
            .isRead(false)
            .superAdminId(1L)
            .build();

        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));

        assertThrows(ResourceNotFoundException.class, () ->
            service.markNotificationRead("1", otherUser));
    }

    @Test
    void markNotificationRead_notificationNotFound_throwsException() {
        when(notificationRepository.findById(any())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
            service.markNotificationRead("999", testUser));
    }
}