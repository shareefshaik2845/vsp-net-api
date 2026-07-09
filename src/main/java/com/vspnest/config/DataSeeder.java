package com.vspnest.config;

import com.vspnest.rbac.RoleDefinition;
import com.vspnest.rbac.RoleDefinitionRepository;
import com.vspnest.rbac.RolePermission;
import com.vspnest.user.Role;
import com.vspnest.user.User;
import com.vspnest.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleDefinitionRepository roleDefinitionRepository;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Database already has users, skipping seeder");
            return;
        }

        log.info("Seeding database with default users...");

        User superAdmin = userRepository.save(User.builder()
                .name("Super Admin")
                .email("superadmin@vspnest.com")
                .password(passwordEncoder.encode("admin123"))
                .phone("+91 98765 43210")
                .role(Role.SUPER_ADMIN)
                .isActive(true)
                .build());

        userRepository.save(User.builder()
                .name("Vikram Rathore")
                .email("admin@vspnest.com")
                .password(passwordEncoder.encode("admin123"))
                .phone("+91 99887 76655")
                .role(Role.ADMIN)
                .superAdminId(superAdmin.getId())
                .isActive(true)
                .build());

        userRepository.save(User.builder()
                .name("Rohit Verma")
                .email("housekeeping.staff@vspnest.com")
                .password(passwordEncoder.encode("staff123"))
                .phone("+91 88776 65544")
                .role(Role.STAFF)
                .superAdminId(superAdmin.getId())
                .isActive(true)
                .build());

        userRepository.save(User.builder()
                .name("Priya Mehta")
                .email("accountant@vspnest.com")
                .password(passwordEncoder.encode("accountant123"))
                .phone("+91 77665 54433")
                .role(Role.ACCOUNTANT)
                .superAdminId(superAdmin.getId())
                .isActive(true)
                .build());

        userRepository.save(User.builder()
                .name("Ananya Sharma")
                .email("ananya@rediff.com")
                .password(passwordEncoder.encode("customer123"))
                .phone("+91 94432 12345")
                .role(Role.CUSTOMER)
                .superAdminId(superAdmin.getId())
                .isActive(true)
                .build());

        log.info("Seeded {} users: superadmin, admin, staff, accountant, customer", userRepository.count());

        seedRoleDefinitions(superAdmin.getId());
    }

    private void seedRoleDefinitions(Long superAdminId) {
        if (roleDefinitionRepository.count() > 0) {
            log.info("Role definitions already seeded ({} found)", roleDefinitionRepository.count());
            return;
        }

        log.info("Seeding role definitions and permissions...");

        roleDefinitionRepository.save(RoleDefinition.builder()
                .id("SUPER_ADMIN")
                .displayName("Super Admin")
                .description("Full system access with all permissions")
                .isSystem(true)
                .superAdminId(superAdminId)
                .permissions(allResourcesPermitAll())
                .build());

        roleDefinitionRepository.save(RoleDefinition.builder()
                .id("ADMIN")
                .displayName("Admin")
                .description("Resort and property administration")
                .isSystem(true)
                .superAdminId(superAdminId)
                .permissions(adminPermissions())
                .build());

        roleDefinitionRepository.save(RoleDefinition.builder()
                .id("STAFF")
                .displayName("Staff")
                .description("Housekeeping and concierge operations")
                .isSystem(true)
                .superAdminId(superAdminId)
                .permissions(staffPermissions())
                .build());

        roleDefinitionRepository.save(RoleDefinition.builder()
                .id("ACCOUNTANT")
                .displayName("Accountant")
                .description("Financial and invoice management")
                .isSystem(true)
                .superAdminId(superAdminId)
                .permissions(accountantPermissions())
                .build());

        roleDefinitionRepository.save(RoleDefinition.builder()
                .id("CUSTOMER")
                .displayName("Customer")
                .description("Regular end user who books stays")
                .isSystem(true)
                .superAdminId(superAdminId)
                .permissions(customerPermissions())
                .build());

        log.info("Seeded 5 role definitions with permissions");
    }

    private List<RolePermission> perm(String resource, String actions) {
        List<RolePermission> list = new ArrayList<>();
        list.add(RolePermission.builder().resource(resource).actions(actions).build());
        return list;
    }

    private List<RolePermission> listOf(String... resourceActionPairs) {
        List<RolePermission> list = new ArrayList<>();
        for (int i = 0; i < resourceActionPairs.length; i += 2) {
            list.add(RolePermission.builder()
                    .resource(resourceActionPairs[i])
                    .actions(resourceActionPairs[i + 1])
                    .build());
        }
        return list;
    }

    private List<RolePermission> allResourcesPermitAll() {
        return listOf(
                "booking", "create,read,update,delete,cancel,approve",
                "property", "create,read,update,delete",
                "invoice", "create,read,update,delete,approve,refund",
                "payment", "create,read,update,refund",
                "user", "create,read,update,delete",
                "pricing", "create,read,update,delete",
                "housekeeping", "create,read,update,delete",
                "concierge", "create,read,update,delete",
                "coupon", "create,read,update,delete",
                "ota", "create,read,update,delete",
                "analytics", "read",
                "calendar", "create,read,update,delete",
                "settings", "create,read,update,delete",
                "notification", "create,read,update,delete",
                "favorite", "create,read,delete",
                "audit", "read",
                "role", "create,read,update,delete",
                "approval", "read,approve,reject"
        );
    }

    private List<RolePermission> adminPermissions() {
        return listOf(
                "booking", "create,read,update,delete,cancel",
                "property", "create,read,update",
                "invoice", "read,approve",
                "payment", "read,refund",
                "user", "read",
                "pricing", "create,read,update",
                "housekeeping", "read,update",
                "concierge", "read,update",
                "coupon", "create,read,update,delete",
                "ota", "read,update",
                "analytics", "read",
                "calendar", "create,read,update,delete",
                "settings", "read,update",
                "notification", "read",
                "approval", "read,approve"
        );
    }

    private List<RolePermission> staffPermissions() {
        return listOf(
                "housekeeping", "read,update",
                "concierge", "read,update",
                "booking", "read",
                "property", "read",
                "notification", "read"
        );
    }

    private List<RolePermission> accountantPermissions() {
        return listOf(
                "invoice", "read,approve",
                "payment", "read,refund",
                "booking", "read",
                "audit", "read",
                "analytics", "read",
                "notification", "read"
        );
    }

    private List<RolePermission> customerPermissions() {
        return listOf(
                "booking", "create,read,cancel",
                "invoice", "read",
                "payment", "read",
                "property", "read",
                "favorite", "create,read,delete",
                "concierge", "create,read",
                "notification", "read,update"
        );
    }
}