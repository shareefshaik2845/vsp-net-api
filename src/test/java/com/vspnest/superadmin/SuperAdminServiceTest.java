package com.vspnest.superadmin;

import com.vspnest.common.exception.BadRequestException;
import org.springframework.security.access.AccessDeniedException;
import com.vspnest.rbac.RoleDefinition;
import com.vspnest.rbac.RoleDefinitionRepository;
import com.vspnest.superadmin.dto.PermissionItem;
import com.vspnest.superadmin.dto.RoleUpdateRequest;
import com.vspnest.user.Role;
import com.vspnest.user.User;
import com.vspnest.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SuperAdminServiceTest {

    @Mock private com.vspnest.property.PropertyRepository propertyRepository;
    @Mock private UserRepository userRepository;
    @Mock private com.vspnest.approval.ApprovalRequestRepository approvalRequestRepository;
    @Mock private RoleDefinitionRepository roleDefinitionRepository;
    @Mock private com.vspnest.audit.AuditLogRepository auditLogRepository;
    @Mock private com.vspnest.settings.AppSettingsRepository appSettingsRepository;
    @Mock private com.vspnest.booking.BookingRepository bookingRepository;
    @Mock private com.vspnest.booking.CalendarBlockRepository calendarBlockRepository;
    @Mock private com.vspnest.coupon.CouponRepository couponRepository;
    @Mock private com.vspnest.pricing.PricingRuleRepository pricingRuleRepository;
    @Mock private com.vspnest.ota.OTAConfigRepository otaConfigRepository;
    @Mock private com.vspnest.housekeeping.HousekeepingTaskRepository housekeepingTaskRepository;
    @Mock private com.vspnest.notification.NotificationRepository notificationRepository;
    @Mock private com.vspnest.payment.PaymentRepository paymentRepository;
    @Mock private com.vspnest.payment.InvoiceRepository invoiceRepository;
    @Mock private com.vspnest.payment.RefundRepository refundRepository;
    @Mock private com.vspnest.concierge.ConciergeRequestRepository conciergeRequestRepository;
    @Mock private com.vspnest.roster.RosterRepository rosterRepository;
    @Mock private com.vspnest.property.FavoriteRepository favoriteRepository;
    @Mock private com.vspnest.storage.FileStorageService fileStorageService;
    @Mock private PasswordEncoder passwordEncoder;

    private SuperAdminService service;
    private User superAdminUser;

    @BeforeEach
    void setUp() {
        service = new SuperAdminService(
            propertyRepository, userRepository, approvalRequestRepository,
            roleDefinitionRepository, auditLogRepository, appSettingsRepository,
            bookingRepository, calendarBlockRepository, couponRepository,
            pricingRuleRepository, otaConfigRepository, housekeepingTaskRepository,
            notificationRepository, paymentRepository, invoiceRepository,
            refundRepository, conciergeRequestRepository, rosterRepository,
            favoriteRepository, passwordEncoder, fileStorageService
        );

        superAdminUser = User.builder()
            .id(1L)
            .email("superadmin@test.com")
            .name("Super Admin")
            .role(Role.SUPER_ADMIN)
            .isActive(true)
            .superAdminId(1L)
            .build();
    }

    // ─── updateRole tests ───

    @Test
    void updateRole_systemRoleWithNullDisplayName_shouldSucceed() {
        RoleDefinition role = RoleDefinition.builder()
            .id("CUSTOMER")
            .displayName("Customer Suite")
            .description("Standard customer access")
            .isSystem(true)
            .superAdminId(null)
            .permissions(new ArrayList<>())
            .build();

        RoleUpdateRequest request = RoleUpdateRequest.builder()
            .displayName(null)
            .description(null)
            .permissions(List.of(
                PermissionItem.builder().resource("booking").actions(List.of("create", "read")).build()
            ))
            .build();

        when(roleDefinitionRepository.findById("CUSTOMER")).thenReturn(Optional.of(role));
        when(roleDefinitionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var result = service.updateRole(superAdminUser, "CUSTOMER", request);

        assertNotNull(result);
        verify(roleDefinitionRepository).save(role);
        assertEquals(1, role.getPermissions().size());
    }

    @Test
    void updateRole_systemRoleWithEmptyDisplayName_shouldSucceed() {
        RoleDefinition role = RoleDefinition.builder()
            .id("CUSTOMER")
            .displayName("Customer Suite")
            .description("Standard customer access")
            .isSystem(true)
            .superAdminId(null)
            .permissions(new ArrayList<>())
            .build();

        RoleUpdateRequest request = RoleUpdateRequest.builder()
            .displayName("")
            .description("")
            .permissions(List.of(
                PermissionItem.builder().resource("booking").actions(List.of("create", "read")).build()
            ))
            .build();

        when(roleDefinitionRepository.findById("CUSTOMER")).thenReturn(Optional.of(role));
        when(roleDefinitionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var result = service.updateRole(superAdminUser, "CUSTOMER", request);

        assertNotNull(result);
        verify(roleDefinitionRepository).save(role);
    }

    @Test
    void updateRole_systemRoleWithNonEmptyDisplayName_shouldThrow() {
        RoleDefinition role = RoleDefinition.builder()
            .id("CUSTOMER")
            .displayName("Customer Suite")
            .isSystem(true)
            .permissions(new ArrayList<>())
            .build();

        RoleUpdateRequest request = RoleUpdateRequest.builder()
            .displayName("Custom Name")
            .build();

        when(roleDefinitionRepository.findById("CUSTOMER")).thenReturn(Optional.of(role));

        assertThrows(BadRequestException.class, () ->
            service.updateRole(superAdminUser, "CUSTOMER", request));
    }

    @Test
    void updateRole_customRoleWithDisplayName_shouldUpdate() {
        RoleDefinition role = RoleDefinition.builder()
            .id("CUSTOM_ROLE")
            .displayName("Old Name")
            .isSystem(false)
            .superAdminId(1L)
            .permissions(new ArrayList<>())
            .build();

        RoleUpdateRequest request = RoleUpdateRequest.builder()
            .displayName("New Name")
            .description("New description")
            .permissions(List.of(
                PermissionItem.builder().resource("booking").actions(List.of("read")).build()
            ))
            .build();

        when(roleDefinitionRepository.findById("CUSTOM_ROLE")).thenReturn(Optional.of(role));
        when(roleDefinitionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var result = service.updateRole(superAdminUser, "CUSTOM_ROLE", request);

        assertNotNull(result);
        assertEquals("New Name", role.getDisplayName());
        assertEquals("New description", role.getDescription());
        verify(roleDefinitionRepository).save(role);
    }

    @Test
    void updateRole_customRoleNotOwnedByTenant_shouldThrow() {
        RoleDefinition role = RoleDefinition.builder()
            .id("OTHER_ROLE")
            .isSystem(false)
            .superAdminId(999L)
            .permissions(new ArrayList<>())
            .build();

        RoleUpdateRequest request = RoleUpdateRequest.builder()
            .displayName("Test")
            .build();

        when(roleDefinitionRepository.findById("OTHER_ROLE")).thenReturn(Optional.of(role));

        assertThrows(AccessDeniedException.class, () ->
            service.updateRole(superAdminUser, "OTHER_ROLE", request));
    }

    // ─── deleteUser tests ───

    @Test
    void deleteUser_lastSuperAdmin_shouldThrow() {
        User targetAdmin = User.builder()
            .id(2L)
            .email("admin2@test.com")
            .role(Role.SUPER_ADMIN)
            .superAdminId(1L)
            .isActive(true)
            .build();

        when(userRepository.findById(2L)).thenReturn(Optional.of(targetAdmin));
        when(userRepository.countByRoleAndSuperAdminId(Role.SUPER_ADMIN, 1L)).thenReturn(1L);

        assertThrows(BadRequestException.class, () ->
            service.deleteUser(superAdminUser, "2"));
    }

    @Test
    void deleteUser_multipleSuperAdmins_shouldSucceed() {
        User targetAdmin = User.builder()
            .id(2L)
            .email("admin2@test.com")
            .role(Role.SUPER_ADMIN)
            .superAdminId(1L)
            .isActive(true)
            .build();

        when(userRepository.findById(2L)).thenReturn(Optional.of(targetAdmin));
        when(userRepository.countByRoleAndSuperAdminId(Role.SUPER_ADMIN, 1L)).thenReturn(2L);

        service.deleteUser(superAdminUser, "2");

        assertFalse(targetAdmin.isActive());
        verify(userRepository).save(targetAdmin);
    }

    @Test
    void deleteUser_nonSuperAdmin_shouldNotCheckCount() {
        User targetUser = User.builder()
            .id(3L)
            .email("staff@test.com")
            .role(Role.STAFF)
            .superAdminId(1L)
            .isActive(true)
            .build();

        when(userRepository.findById(3L)).thenReturn(Optional.of(targetUser));

        service.deleteUser(superAdminUser, "3");

        assertFalse(targetUser.isActive());
        verify(userRepository, never()).countByRoleAndSuperAdminId(any(), any());
        verify(userRepository).save(targetUser);
    }
}
