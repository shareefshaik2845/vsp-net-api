package com.vspnest.admin;

import com.vspnest.admin.dto.DashboardResponse;
import com.vspnest.admin.dto.PropertyListItem;
import com.vspnest.booking.Booking;
import com.vspnest.booking.BookingRepository;
import com.vspnest.booking.CalendarBlockRepository;
import com.vspnest.concierge.ConciergeRequestRepository;
import com.vspnest.coupon.CouponRepository;
import com.vspnest.housekeeping.HousekeepingTaskRepository;
import com.vspnest.notification.NotificationRepository;
import com.vspnest.ota.OTAConfigRepository;
import com.vspnest.pricing.PricingRuleRepository;
import com.vspnest.property.Property;
import com.vspnest.property.PropertyImage;
import com.vspnest.property.PropertyRepository;
import com.vspnest.settings.AppSettings;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private PropertyRepository propertyRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private CalendarBlockRepository calendarBlockRepository;
    @Mock private PricingRuleRepository pricingRuleRepository;
    @Mock private CouponRepository couponRepository;
    @Mock private OTAConfigRepository otaConfigRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private AppSettingsRepository appSettingsRepository;
    @Mock private UserRepository userRepository;
    @Mock private HousekeepingTaskRepository housekeepingTaskRepository;
    @Mock private ConciergeRequestRepository conciergeRequestRepository;
    @Mock private PasswordEncoder passwordEncoder;

    private AdminService service;
    private User testUser;
    private Property testProperty;

    @BeforeEach
    void setUp() {
        service = new AdminService(
            propertyRepository, bookingRepository, calendarBlockRepository,
            pricingRuleRepository, couponRepository, otaConfigRepository,
            notificationRepository, appSettingsRepository, userRepository,
            housekeepingTaskRepository, conciergeRequestRepository, passwordEncoder
        );

        testUser = User.builder()
            .id(1L)
            .name("Admin User")
            .email("admin@test.com")
            .role(Role.ADMIN)
            .isActive(true)
            .superAdminId(1L)
            .build();

        testProperty = Property.builder()
            .id(1L)
            .name("Test Villa")
            .tagline("Luxury villa")
            .description("A beautiful test villa")
            .location("Goa")
            .state("Goa")
            .city("North Goa")
            .basePriceWeekday(BigDecimal.valueOf(200))
            .basePriceWeekend(BigDecimal.valueOf(250))
            .extraGuestCharge(BigDecimal.valueOf(50))
            .cleaningFee(BigDecimal.valueOf(25))
            .amenities("[{\"icon\":\"wifi\",\"label\":\"WiFi\",\"category\":\"amenity\"}]")
            .houseRules("[\"No smoking\"]")
            .isActive(true)
            .superAdminId(1L)
            .build();
    }

    @Test
    void getDashboard_returnsSalesChart() {
        Booking booking = Booking.builder()
            .id(1L)
            .user(testUser)
            .property(testProperty)
            .checkInDate(LocalDate.now().minusDays(5))
            .checkOutDate(LocalDate.now())
            .totalAmount(BigDecimal.valueOf(600))
            .status(Booking.BookingStatus.CONFIRMED)
            .superAdminId(1L)
            .build();

        when(bookingRepository.findBySuperAdminId(1L)).thenReturn(List.of(booking));
        when(bookingRepository.countBySuperAdminId(1L)).thenReturn(1L);
        when(bookingRepository.countByStatusAndSuperAdminId(any(), eq(1L))).thenReturn(0L);
        when(notificationRepository.findAllBySuperAdminIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

        DashboardResponse dashboard = service.getDashboard(testUser);

        assertNotNull(dashboard);
        assertNotNull(dashboard.getSalesChart());
        assertFalse(dashboard.getSalesChart().isEmpty());
    }

    @Test
    void getDashboard_returnsMetricsInsights() {
        Booking booking = Booking.builder()
            .id(1L)
            .user(testUser)
            .property(testProperty)
            .checkInDate(LocalDate.now().minusDays(3))
            .checkOutDate(LocalDate.now())
            .totalAmount(BigDecimal.valueOf(400))
            .status(Booking.BookingStatus.CONFIRMED)
            .superAdminId(1L)
            .build();

        when(bookingRepository.findBySuperAdminId(1L)).thenReturn(List.of(booking));
        when(bookingRepository.countBySuperAdminId(1L)).thenReturn(1L);
        when(bookingRepository.countByStatusAndSuperAdminId(any(), eq(1L))).thenReturn(0L);
        when(notificationRepository.findAllBySuperAdminIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

        DashboardResponse dashboard = service.getDashboard(testUser);

        assertNotNull(dashboard);
        assertNotNull(dashboard.getMetricsInsights());
        assertEquals(4, dashboard.getMetricsInsights().size());
    }

    @Test
    void getDashboard_returnsKpis() {
        Booking booking = Booking.builder()
            .id(1L)
            .user(testUser)
            .property(testProperty)
            .checkInDate(LocalDate.now().minusDays(2))
            .checkOutDate(LocalDate.now())
            .totalAmount(BigDecimal.valueOf(500))
            .status(Booking.BookingStatus.CONFIRMED)
            .superAdminId(1L)
            .build();

        when(bookingRepository.findBySuperAdminId(1L)).thenReturn(List.of(booking));
        when(bookingRepository.countBySuperAdminId(1L)).thenReturn(1L);
        when(bookingRepository.countByStatusAndSuperAdminId(any(), eq(1L))).thenReturn(0L);
        when(notificationRepository.findAllBySuperAdminIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

        DashboardResponse dashboard = service.getDashboard(testUser);

        assertNotNull(dashboard);
        assertTrue(dashboard.getTotalBookings() >= 0);
        assertNotNull(dashboard.getRevenueThisMonth());
        assertNotNull(dashboard.getRevenueToday());
    }

    @Test
    void getProperties_returnsPropertiesWithAllFields() {
        when(appSettingsRepository.findBySuperAdminId(1L)).thenReturn(Optional.empty());
        when(propertyRepository.findByIsActiveTrueAndSuperAdminId(1L)).thenReturn(List.of(testProperty));

        List<PropertyListItem> properties = service.getProperties(testUser);

        assertNotNull(properties);
        assertFalse(properties.isEmpty());

        PropertyListItem item = properties.get(0);
        assertEquals("1", item.getId());
        assertEquals("Test Villa", item.getName());
        assertEquals("Luxury villa", item.getTagline());
        assertEquals("A beautiful test villa", item.getDescription());
        assertEquals("Goa", item.getLocation());
        assertEquals("Goa", item.getState());
        assertEquals("North Goa", item.getCity());
        assertEquals(BigDecimal.valueOf(200), item.getBasePriceWeekday());
        assertEquals(BigDecimal.valueOf(250), item.getBasePriceWeekend());
        assertEquals(BigDecimal.valueOf(50), item.getExtraGuestCharge());
        assertEquals(BigDecimal.valueOf(25), item.getCleaningFee());
        assertNotNull(item.getAmenities());
        assertFalse(item.getAmenities().isEmpty());
        assertNotNull(item.getRules());
        assertFalse(item.getRules().isEmpty());
    }

    @Test
    void getProperties_returnsGalleryFromPropertyImages() {
        PropertyImage primaryImage = PropertyImage.builder()
            .id(1L)
            .imageUrl("https://example.com/primary.jpg")
            .isPrimary(true)
            .sortOrder(1)
            .build();

        PropertyImage galleryImage = PropertyImage.builder()
            .id(2L)
            .imageUrl("https://example.com/gallery1.jpg")
            .isPrimary(false)
            .sortOrder(2)
            .build();

        Property propertyWithImages = Property.builder()
            .id(2L)
            .name("Gallery Villa")
            .images(List.of(primaryImage, galleryImage))
            .superAdminId(1L)
            .isActive(true)
            .build();

        when(appSettingsRepository.findBySuperAdminId(1L)).thenReturn(Optional.empty());
        when(propertyRepository.findByIsActiveTrueAndSuperAdminId(1L)).thenReturn(List.of(propertyWithImages));

        List<PropertyListItem> properties = service.getProperties(testUser);

        assertNotNull(properties);
        PropertyListItem item = properties.get(0);
        assertEquals("https://example.com/primary.jpg", item.getImage());
        assertNotNull(item.getGallery());
        assertEquals(1, item.getGallery().size());
        assertEquals("https://example.com/gallery1.jpg", item.getGallery().get(0));
    }

    @Test
    void getProperties_emptyTenant_returnsEmptyList() {
        User noTenantUser = User.builder().id(2L).name("No Tenant").email("no@tenant.com").build();

        List<PropertyListItem> properties = service.getProperties(noTenantUser);

        assertNotNull(properties);
        assertTrue(properties.isEmpty());
    }
}