package com.vspnest.superadmin;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vspnest.common.dto.ApiResponse;
import com.vspnest.superadmin.dto.*;
import com.vspnest.user.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/super-admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Super Admin", description = "Super admin operations for system-wide management")
public class SuperAdminController {

    private final SuperAdminService superAdminService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Operation(summary = "Revenue summary", description = "Returns aggregated revenue data across all properties for charts and dashboards")
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Revenue data"))
    @GetMapping("/analytics/revenue")
    public ResponseEntity<ApiResponse<AnalyticsResponse>> getRevenueSummary(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getRevenueSummary(user)));
    }

    @Operation(summary = "Booking sources breakdown", description = "Returns booking source distribution (direct, OTA, etc.) for analytics")
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Booking sources list"))
    @GetMapping("/analytics/booking-sources")
    public ResponseEntity<ApiResponse<List<BookingSourceResponse>>> getBookingSources(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getBookingSources(user)));
    }

    @Operation(summary = "Resort revenue table", description = "Returns per-property revenue data for the revenue table view")
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Per-property revenue"))
    @GetMapping("/analytics/resort-revenue-table")
    public ResponseEntity<ApiResponse<List<PropertyRevenueResponse>>> getResortRevenueTable(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getResortRevenueTable(user)));
    }

    @Operation(summary = "Get global settings", description = "Retrieves the current global application settings (tax, currency, defaults)")
    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<GlobalSettings>> getSettings(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getSettings(user)));
    }

    @Operation(summary = "Update global settings", description = "Updates global application settings such as tax rate, currency, deposit rate, etc.")
    @PutMapping("/settings")
    public ResponseEntity<ApiResponse<GlobalSettings>> updateSettings(@AuthenticationPrincipal User user, @Valid @RequestBody GlobalSettingsUpdateRequest request) {
        GlobalSettings updated = superAdminService.updateSettings(user, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Global settings updated successfully"));
    }

    @Operation(summary = "Factory reset", description = "Purges all tenant data and resets the system to factory defaults. Irreversible.")
    @PostMapping("/system/factory-reset")
    public ResponseEntity<ApiResponse<Void>> factoryReset(@AuthenticationPrincipal User user) {
        superAdminService.factoryReset(user);
        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("System has been reset to factory defaults. All data has been purged.")
                        .build());
    }

    @Operation(summary = "Get database schema metadata", description = "Returns entity relationship metadata for the admin database browser")
    @GetMapping("/system/schema")
    public ResponseEntity<ApiResponse<SchemaResponse>> getSchema(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getSchema(user)));
    }

    @Operation(summary = "Upload a single image", description = "Uploads an image file and returns the URL. Used for property thumbnails and avatars.")
    @PostMapping(value = "/properties/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ImageUploadResponse>> uploadImage(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Image file to upload (JPEG, PNG, WEBP)", content = @Content(mediaType = MediaType.ALL_VALUE))
            @RequestPart("file") MultipartFile file) {
        ImageUploadResponse response = superAdminService.uploadImage(user, file);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @Operation(summary = "Upload multiple images", description = "Uploads multiple image files and returns their URLs for gallery storage")
    @PostMapping(value = "/properties/upload-gallery", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<List<ImageUploadResponse>>> uploadGallery(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Array of image files to upload")
            @RequestPart("files") MultipartFile[] files) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.uploadGallery(user, files)));
    }

    @Operation(summary = "List all properties", description = "Returns all properties managed by this tenant")
    @GetMapping("/properties")
    public ResponseEntity<ApiResponse<List<PropertyResponse>>> getProperties(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getProperties(user)));
    }

    @Operation(summary = "Create a property", description = "Creates a new property/resort with metadata, amenities, images and gallery")
    @PostMapping(value = "/properties", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PropertyResponse>> createProperty(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Property name") @RequestParam("name") String name,
            @Parameter(description = "Short tagline for the property") @RequestParam("tagline") String tagline,
            @Parameter(description = "Full description") @RequestParam("description") String description,
            @Parameter(description = "Location address") @RequestParam("location") String location,
            @Parameter(description = "State/region") @RequestParam("state") String state,
            @Parameter(description = "City") @RequestParam("city") String city,
            @Parameter(description = "Weekday base price per night") @RequestParam("basePriceWeekday") BigDecimal basePriceWeekday,
            @Parameter(description = "Weekend base price per night") @RequestParam("basePriceWeekend") BigDecimal basePriceWeekend,
            @Parameter(description = "Charge per extra guest beyond max occupancy") @RequestParam("extraGuestCharge") BigDecimal extraGuestCharge,
            @Parameter(description = "One-time cleaning fee") @RequestParam("cleaningFee") BigDecimal cleaningFee,
            @Parameter(description = "Primary image file (JPEG, PNG, WEBP)", content = @Content(mediaType = MediaType.ALL_VALUE))
            @RequestPart(value = "image", required = false) MultipartFile image,
            @Parameter(description = "Gallery image files", content = @Content(mediaType = MediaType.ALL_VALUE))
            @RequestPart(value = "gallery", required = false) MultipartFile[] gallery,
            @Parameter(description = "JSON array of amenity strings") @RequestParam("amenities") String amenities,
            @Parameter(description = "JSON object of house rules") @RequestParam("rules") String rules) {

        PropertyResponse created = superAdminService.createProperty(user, name, tagline, description,
                location, state, city, basePriceWeekday, basePriceWeekend, extraGuestCharge, cleaningFee,
                image, gallery, amenities, rules);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created,
                        "Resort '" + created.getName() + "' has been onboarded successfully"));
    }

    @Operation(summary = "Get a single property", description = "Returns full property details by ID")
    @GetMapping("/properties/{id}")
    public ResponseEntity<ApiResponse<PropertyResponse>> getProperty(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Property ID") @PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getProperty(user, id)));
    }

    @Operation(summary = "Update a property", description = "Updates property details, images, and gallery. Only provided fields are changed.")
    @PutMapping(value = "/properties/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PropertyResponse>> updateProperty(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Property ID") @PathVariable String id,
            @Parameter(description = "Property name") @RequestParam(value = "name", required = false) String name,
            @Parameter(description = "Short tagline") @RequestParam(value = "tagline", required = false) String tagline,
            @Parameter(description = "Full description") @RequestParam(value = "description", required = false) String description,
            @Parameter(description = "Location address") @RequestParam(value = "location", required = false) String location,
            @Parameter(description = "State/region") @RequestParam(value = "state", required = false) String state,
            @Parameter(description = "City") @RequestParam(value = "city", required = false) String city,
            @Parameter(description = "Weekday base price per night") @RequestParam(value = "basePriceWeekday", required = false) BigDecimal basePriceWeekday,
            @Parameter(description = "Weekend base price per night") @RequestParam(value = "basePriceWeekend", required = false) BigDecimal basePriceWeekend,
            @Parameter(description = "Extra guest charge") @RequestParam(value = "extraGuestCharge", required = false) BigDecimal extraGuestCharge,
            @Parameter(description = "Cleaning fee") @RequestParam(value = "cleaningFee", required = false) BigDecimal cleaningFee,
            @Parameter(description = "New primary image (replaces existing)", content = @Content(mediaType = MediaType.ALL_VALUE))
            @RequestPart(value = "image", required = false) MultipartFile image,
            @Parameter(description = "New gallery images to append", content = @Content(mediaType = MediaType.ALL_VALUE))
            @RequestPart(value = "gallery", required = false) MultipartFile[] gallery,
            @Parameter(description = "JSON array of gallery URLs to remove") @RequestParam(value = "galleryUrlsToRemove", required = false) String galleryUrlsToRemove,
            @Parameter(description = "JSON array of amenity strings") @RequestParam(value = "amenities", required = false) String amenities,
            @Parameter(description = "JSON object of house rules") @RequestParam(value = "rules", required = false) String rules) {

        PropertyResponse updated = superAdminService.updateProperty(user, id, name, tagline, description,
                location, state, city, basePriceWeekday, basePriceWeekend, extraGuestCharge, cleaningFee,
                image, gallery, amenities, rules, galleryUrlsToRemove);

        return ResponseEntity.ok(ApiResponse.ok(updated, "Property " + id + " updated successfully"));
    }

    @Operation(summary = "Delete a property", description = "Permanently deletes a property and all associated images. Irreversible.")
    @DeleteMapping("/properties/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProperty(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Property ID") @PathVariable String id) {
        superAdminService.deleteProperty(user, id);
        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Property " + id + " has been permanently deleted. All associated images have been removed from storage.")
                        .build());
    }

    @Operation(summary = "List users", description = "Returns paginated list of users with optional role, status, and search filters")
    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getUsers(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Filter by role: ADMIN, STAFF, ACCOUNTANT, CUSTOMER") @RequestParam(value = "role", required = false) String role,
            @Parameter(description = "Filter by status: active, inactive") @RequestParam(value = "status", required = false) String status,
            @Parameter(description = "Search term for name or email") @RequestParam(value = "search", required = false) String search,
            @Parameter(description = "Page number (1-based)") @RequestParam(value = "page", defaultValue = "1") int page,
            @Parameter(description = "Results per page (max 100)") @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {

        Map<String, Object> result = superAdminService.getUsers(user, role, status, search, page, pageSize);
        @SuppressWarnings("unchecked")
        List<UserResponse> users = (List<UserResponse>) result.get("users");
        PaginationInfo pagination = (PaginationInfo) result.get("pagination");

        return ResponseEntity.ok(
                ApiResponse.<List<UserResponse>>builder()
                        .success(true)
                        .data(users)
                        .pagination(pagination)
                        .build());
    }

    @Operation(summary = "Create a user", description = "Creates a new user (admin, staff, accountant, or customer) under this tenant")
    @PostMapping(value = "/users", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Full name") @RequestParam("name") String name,
            @Parameter(description = "Email address (used as login)") @RequestParam("email") String email,
            @Parameter(description = "Password (min 6 characters)") @RequestParam("password") String password,
            @Parameter(description = "Phone number") @RequestParam(value = "phone", required = false) String phone,
            @Parameter(description = "Role: ADMIN, STAFF, ACCOUNTANT, CUSTOMER") @RequestParam("role") String role,
            @Parameter(description = "Account status: active, inactive") @RequestParam(value = "status", defaultValue = "active") String status,
            @Parameter(description = "Avatar image file", content = @Content(mediaType = MediaType.ALL_VALUE))
            @RequestPart(value = "avatar", required = false) MultipartFile avatar) {

        Map<String, Object> result = superAdminService.createUser(user, name, email, password, phone, role, status);
        UserResponse userResponse = (UserResponse) result.get("user");
        String roleLabel = (String) result.get("roleLabel");

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(userResponse, "User '" + name + "' created successfully as " + roleLabel));
    }

    @Operation(summary = "Get a single user", description = "Returns full user details including role and account status")
    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUser(
            @AuthenticationPrincipal User user,
            @Parameter(description = "User ID") @PathVariable String id) {
        Map<String, Object> result = superAdminService.getUser(user, id);
        UserResponse userResponse = (UserResponse) result.get("user");
        return ResponseEntity.ok(ApiResponse.ok(userResponse));
    }

    @Operation(summary = "Update a user", description = "Updates user profile fields. Only provided values are changed.")
    @PutMapping(value = "/users/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @AuthenticationPrincipal User user,
            @Parameter(description = "User ID") @PathVariable String id,
            @Parameter(description = "New full name") @RequestParam(value = "name", required = false) String name,
            @Parameter(description = "New phone number") @RequestParam(value = "phone", required = false) String phone,
            @Parameter(description = "New account status: active, inactive") @RequestParam(value = "status", required = false) String status,
            @Parameter(description = "New role: ADMIN, STAFF, ACCOUNTANT, CUSTOMER") @RequestParam(value = "role", required = false) String role,
            @Parameter(description = "New avatar image", content = @Content(mediaType = MediaType.ALL_VALUE))
            @RequestPart(value = "avatar", required = false) MultipartFile avatar) {

        Map<String, Object> result = superAdminService.updateUser(user, id, name, phone, status, role);
        UserResponse userResponse = (UserResponse) result.get("user");

        return ResponseEntity.ok(ApiResponse.ok(userResponse, "User " + id + " updated successfully"));
    }

    @Operation(summary = "Deactivate a user", description = "Deactivates and archives a user account. They will no longer be able to log in.")
    @DeleteMapping("/users/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @AuthenticationPrincipal User user,
            @Parameter(description = "User ID") @PathVariable String id) {
        superAdminService.deleteUser(user, id);
        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("User " + id + " has been deactivated and archived")
                        .build());
    }

    @Operation(summary = "List all approvals", description = "Returns all approval requests (pending, approved, rejected)")
    @GetMapping("/approvals")
    public ResponseEntity<ApiResponse<List<ApprovalResponse>>> getApprovals(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getApprovals(user)));
    }

    @Operation(summary = "List pending approvals", description = "Returns only pending approval requests with count")
    @GetMapping("/approvals/pending")
    public ResponseEntity<ApiResponse<List<ApprovalResponse>>> getPendingApprovals(@AuthenticationPrincipal User user) {
        Map<String, Object> result = superAdminService.getPendingApprovals(user);
        @SuppressWarnings("unchecked")
        List<ApprovalResponse> pending = (List<ApprovalResponse>) result.get("approvals");
        int totalPending = (int) result.get("totalPending");

        return ResponseEntity.ok(
                ApiResponse.<List<ApprovalResponse>>builder()
                        .success(true)
                        .data(pending)
                        .pagination(Map.of("totalPending", totalPending))
                        .build());
    }

    @Operation(summary = "Resolve an approval", description = "Approves or rejects a pending approval request with optional reason")
    @PutMapping("/approvals/{id}/resolve")
    public ResponseEntity<ApiResponse<ApprovalResponse>> resolveApproval(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Approval request ID") @PathVariable String id,
            @Valid @RequestBody ApprovalResolveRequest request) {

        Map<String, Object> result = superAdminService.resolveApproval(user, id, request);
        ApprovalResponse approval = (ApprovalResponse) result.get("approval");
        String message = (String) result.get("message");

        return ResponseEntity.ok(ApiResponse.ok(approval, message));
    }

    @Operation(summary = "List all roles", description = "Returns all role definitions including system and tenant-specific roles with their permissions")
    @GetMapping("/roles")
    public ResponseEntity<ApiResponse<List<RoleResponse>>> getRoles(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getRoles(user)));
    }

    @Operation(summary = "Get a single role", description = "Returns role definition with full permission details")
    @GetMapping("/roles/{id}")
    public ResponseEntity<ApiResponse<RoleResponse>> getRole(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Role ID (e.g. ADMIN, STAFF, or custom role ID)") @PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getRole(user, id)));
    }

    @Operation(summary = "Update role permissions", description = "Updates role display name, description, and permission matrix. System role displayName/description cannot be changed.")
    @PutMapping("/roles/{id}")
    public ResponseEntity<ApiResponse<RoleResponse>> updateRole(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Role ID (e.g. ADMIN, STAFF, or custom role ID)") @PathVariable String id,
            @Valid @RequestBody RoleUpdateRequest request) {

        Map<String, Object> result = superAdminService.updateRole(user, id, request);
        RoleResponse role = (RoleResponse) result.get("role");

        return ResponseEntity.ok(ApiResponse.ok(role, "Role " + id + " updated successfully"));
    }

    @Operation(summary = "List all bookings", description = "Returns all bookings across all properties for cross-property management")
    @GetMapping("/bookings")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAllBookings(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getAllBookings(user)));
    }

    @Operation(summary = "List all notifications", description = "Returns all system-wide notifications")
    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getNotifications(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getAllNotifications(user)));
    }

    @Operation(summary = "Create a notification", description = "Creates a new system notification for a user or broadcast")
    @PostMapping("/notifications")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createNotification(
            @AuthenticationPrincipal User user,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Notification payload with title, message, type, and optional referenceType/referenceId")
            @Valid @RequestBody Map<String, Object> body) {
        Map<String, Object> created = superAdminService.createNotification(user,
                (String) body.get("title"),
                (String) body.get("message"),
                (String) body.get("type"),
                (String) body.get("referenceType"),
                body.get("referenceId") != null ? body.get("referenceId").toString() : null);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Notification created"));
    }

    @Operation(summary = "Mark notification as read", description = "Marks a single notification as read")
    @PutMapping("/notifications/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markNotificationRead(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Notification ID") @PathVariable Long id) {
        superAdminService.markNotificationRead(user, id);
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read"));
    }

    @Operation(summary = "Delete a notification", description = "Permanently deletes a notification")
    @DeleteMapping("/notifications/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Notification ID") @PathVariable Long id) {
        superAdminService.deleteNotification(user, id);
        return ResponseEntity.ok(ApiResponse.ok("Notification deleted"));
    }

    @Operation(summary = "Get audit logs", description = "Returns paginated audit logs with optional filters for user, action, and date range")
    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> getAuditLogs(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Filter by user ID") @RequestParam(value = "userId", required = false) String userId,
            @Parameter(description = "Filter by action type") @RequestParam(value = "action", required = false) String action,
            @Parameter(description = "Start date (ISO 8601)") @RequestParam(value = "from", required = false) String from,
            @Parameter(description = "End date (ISO 8601)") @RequestParam(value = "to", required = false) String to,
            @Parameter(description = "Page number (1-based)") @RequestParam(value = "page", defaultValue = "1") int page,
            @Parameter(description = "Results per page (max 100)") @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {

        Map<String, Object> result = superAdminService.getAuditLogs(user, userId, action, from, to, page, pageSize);
        @SuppressWarnings("unchecked")
        List<AuditLogResponse> logs = (List<AuditLogResponse>) result.get("logs");
        PaginationInfo pagination = (PaginationInfo) result.get("pagination");

        return ResponseEntity.ok(
                ApiResponse.<List<AuditLogResponse>>builder()
                        .success(true)
                        .data(logs)
                        .pagination(pagination)
                        .build());
    }
}
