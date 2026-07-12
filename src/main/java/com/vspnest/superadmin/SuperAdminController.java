package com.vspnest.superadmin;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vspnest.common.dto.ApiResponse;
import com.vspnest.superadmin.dto.*;
import com.vspnest.user.User;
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
public class SuperAdminController {

    private final SuperAdminService superAdminService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== Analytics ====================

    @GetMapping("/analytics/revenue")
    public ResponseEntity<ApiResponse<AnalyticsResponse>> getRevenueSummary(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getRevenueSummary(user)));
    }

    @GetMapping("/analytics/booking-sources")
    public ResponseEntity<ApiResponse<List<BookingSourceResponse>>> getBookingSources(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getBookingSources(user)));
    }

    @GetMapping("/analytics/resort-revenue-table")
    public ResponseEntity<ApiResponse<List<PropertyRevenueResponse>>> getResortRevenueTable(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getResortRevenueTable(user)));
    }

    // ==================== Settings ====================

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<GlobalSettings>> getSettings(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getSettings(user)));
    }

    @PutMapping("/settings")
    public ResponseEntity<ApiResponse<GlobalSettings>> updateSettings(@AuthenticationPrincipal User user, @Valid @RequestBody GlobalSettingsUpdateRequest request) {
        GlobalSettings updated = superAdminService.updateSettings(user, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Global settings updated successfully"));
    }

    // ==================== System ====================

    @PostMapping("/system/factory-reset")
    public ResponseEntity<ApiResponse<Void>> factoryReset(@AuthenticationPrincipal User user) {
        superAdminService.factoryReset(user);
        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("System has been reset to factory defaults. All data has been purged.")
                        .build());
    }

    @GetMapping("/system/schema")
    public ResponseEntity<ApiResponse<SchemaResponse>> getSchema(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getSchema(user)));
    }

    // ==================== Properties - Image Upload ====================

    @PostMapping(value = "/properties/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ImageUploadResponse>> uploadImage(@AuthenticationPrincipal User user, @RequestPart("file") MultipartFile file) {
        String filename = file.getOriginalFilename();
        ImageUploadResponse response = superAdminService.uploadImage(user,
                filename != null ? filename : "upload.jpg",
                file.getSize(),
                file.getContentType() != null ? file.getContentType() : "image/jpeg");
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping(value = "/properties/upload-gallery", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<List<ImageUploadResponse>>> uploadGallery(@AuthenticationPrincipal User user, @RequestPart("files[]") MultipartFile[] files) {
        String[] filenames = new String[files.length];
        long[] sizes = new long[files.length];
        String[] mimeTypes = new String[files.length];
        for (int i = 0; i < files.length; i++) {
            filenames[i] = files[i].getOriginalFilename() != null ? files[i].getOriginalFilename() : "upload_" + i + ".jpg";
            sizes[i] = files[i].getSize();
            mimeTypes[i] = files[i].getContentType() != null ? files[i].getContentType() : "image/jpeg";
        }
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.uploadGallery(user, filenames, sizes, mimeTypes)));
    }

    // ==================== Properties CRUD ====================

    @GetMapping("/properties")
    public ResponseEntity<ApiResponse<List<PropertyResponse>>> getProperties(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getProperties(user)));
    }

    @PostMapping(value = "/properties", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PropertyResponse>> createProperty(
            @AuthenticationPrincipal User user,
            @RequestParam("name") String name,
            @RequestParam("tagline") String tagline,
            @RequestParam("description") String description,
            @RequestParam("location") String location,
            @RequestParam("state") String state,
            @RequestParam("city") String city,
            @RequestParam("basePriceWeekday") BigDecimal basePriceWeekday,
            @RequestParam("basePriceWeekend") BigDecimal basePriceWeekend,
            @RequestParam("extraGuestCharge") BigDecimal extraGuestCharge,
            @RequestParam("cleaningFee") BigDecimal cleaningFee,
            @RequestPart(value = "image", required = false) MultipartFile image,
            @RequestPart(value = "gallery", required = false) MultipartFile[] gallery,
            @RequestParam("amenities") String amenities,
            @RequestParam("rules") String rules) {

        String imageFilename = image != null && image.getOriginalFilename() != null ? image.getOriginalFilename() : null;
        String[] galleryFilenames = null;
        if (gallery != null) {
            galleryFilenames = new String[gallery.length];
            for (int i = 0; i < gallery.length; i++) {
                galleryFilenames[i] = gallery[i].getOriginalFilename() != null ? gallery[i].getOriginalFilename() : "gallery_" + i + ".jpg";
            }
        }

        PropertyResponse created = superAdminService.createProperty(user, name, tagline, description,
                location, state, city, basePriceWeekday, basePriceWeekend, extraGuestCharge, cleaningFee,
                imageFilename, galleryFilenames, amenities, rules);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created,
                        "Resort '" + created.getName() + "' has been onboarded successfully"));
    }

    @GetMapping("/properties/{id}")
    public ResponseEntity<ApiResponse<PropertyResponse>> getProperty(@AuthenticationPrincipal User user, @PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getProperty(user, id)));
    }

    @PutMapping(value = "/properties/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PropertyResponse>> updateProperty(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "tagline", required = false) String tagline,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "location", required = false) String location,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "basePriceWeekday", required = false) BigDecimal basePriceWeekday,
            @RequestParam(value = "basePriceWeekend", required = false) BigDecimal basePriceWeekend,
            @RequestParam(value = "extraGuestCharge", required = false) BigDecimal extraGuestCharge,
            @RequestParam(value = "cleaningFee", required = false) BigDecimal cleaningFee,
            @RequestPart(value = "image", required = false) MultipartFile image,
            @RequestPart(value = "gallery", required = false) MultipartFile[] gallery,
            @RequestParam(value = "galleryUrlsToRemove", required = false) String galleryUrlsToRemove,
            @RequestParam(value = "amenities", required = false) String amenities,
            @RequestParam(value = "rules", required = false) String rules) {

        String imageFilename = image != null ? image.getOriginalFilename() : null;
        String[] galleryFilenames = null;
        if (gallery != null) {
            galleryFilenames = new String[gallery.length];
            for (int i = 0; i < gallery.length; i++) {
                galleryFilenames[i] = gallery[i].getOriginalFilename();
            }
        }

        PropertyResponse updated = superAdminService.updateProperty(user, id, name, tagline, description,
                location, state, city, basePriceWeekday, basePriceWeekend, extraGuestCharge, cleaningFee,
                imageFilename, galleryFilenames, amenities, rules, galleryUrlsToRemove);

        return ResponseEntity.ok(ApiResponse.ok(updated, "Property " + id + " updated successfully"));
    }

    @DeleteMapping("/properties/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProperty(@AuthenticationPrincipal User user, @PathVariable String id) {
        superAdminService.deleteProperty(user, id);
        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Property " + id + " has been permanently deleted. All associated images have been removed from storage.")
                        .build());
    }

    // ==================== Users ====================

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getUsers(
            @AuthenticationPrincipal User user,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {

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

    @PostMapping(value = "/users", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @AuthenticationPrincipal User user,
            @RequestParam("name") String name,
            @RequestParam("email") String email,
            @RequestParam("password") String password,
            @RequestParam(value = "phone", required = false) String phone,
            @RequestParam("role") String role,
            @RequestParam(value = "status", defaultValue = "active") String status,
            @RequestPart(value = "avatar", required = false) MultipartFile avatar) {

        Map<String, Object> result = superAdminService.createUser(user, name, email, password, phone, role, status);
        UserResponse userResponse = (UserResponse) result.get("user");
        String roleLabel = (String) result.get("roleLabel");

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(userResponse, "User '" + name + "' created successfully as " + roleLabel));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUser(@AuthenticationPrincipal User user, @PathVariable String id) {
        Map<String, Object> result = superAdminService.getUser(user, id);
        UserResponse userResponse = (UserResponse) result.get("user");
        return ResponseEntity.ok(ApiResponse.ok(userResponse));
    }

    @PutMapping(value = "/users/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "phone", required = false) String phone,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "role", required = false) String role,
            @RequestPart(value = "avatar", required = false) MultipartFile avatar) {

        Map<String, Object> result = superAdminService.updateUser(user, id, name, phone, status, role);
        UserResponse userResponse = (UserResponse) result.get("user");

        return ResponseEntity.ok(ApiResponse.ok(userResponse, "User " + id + " updated successfully"));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@AuthenticationPrincipal User user, @PathVariable String id) {
        superAdminService.deleteUser(user, id);
        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("User " + id + " has been deactivated and archived")
                        .build());
    }

    // ==================== Approvals ====================

    @GetMapping("/approvals")
    public ResponseEntity<ApiResponse<List<ApprovalResponse>>> getApprovals(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getApprovals(user)));
    }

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

    @PutMapping("/approvals/{id}/resolve")
    public ResponseEntity<ApiResponse<ApprovalResponse>> resolveApproval(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @Valid @RequestBody ApprovalResolveRequest request) {

        Map<String, Object> result = superAdminService.resolveApproval(user, id, request);
        ApprovalResponse approval = (ApprovalResponse) result.get("approval");
        String message = (String) result.get("message");

        return ResponseEntity.ok(ApiResponse.ok(approval, message));
    }

    // ==================== Roles ====================

    @GetMapping("/roles")
    public ResponseEntity<ApiResponse<List<RoleResponse>>> getRoles(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getRoles(user)));
    }

    @GetMapping("/roles/{id}")
    public ResponseEntity<ApiResponse<RoleResponse>> getRole(@AuthenticationPrincipal User user, @PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getRole(user, id)));
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PutMapping("/roles/{id}")
    public ResponseEntity<ApiResponse<RoleResponse>> updateRole(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @Valid @RequestBody RoleUpdateRequest request) {

        Map<String, Object> result = superAdminService.updateRole(user, id, request);
        RoleResponse role = (RoleResponse) result.get("role");

        return ResponseEntity.ok(ApiResponse.ok(role, "Role " + id + " updated successfully"));
    }

    // ==================== Audit Logs ====================

    // ==================== Bookings (cross-property) ====================

    @GetMapping("/bookings")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAllBookings(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getAllBookings(user)));
    }

    // ==================== Notifications ====================

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getNotifications(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(superAdminService.getAllNotifications(user)));
    }

    @PostMapping("/notifications")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createNotification(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody Map<String, Object> body) {
        Map<String, Object> created = superAdminService.createNotification(user,
                (String) body.get("title"),
                (String) body.get("message"),
                (String) body.get("type"),
                (String) body.get("referenceType"),
                body.get("referenceId") != null ? body.get("referenceId").toString() : null);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created, "Notification created"));
    }

    @PutMapping("/notifications/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markNotificationRead(@AuthenticationPrincipal User user, @PathVariable Long id) {
        superAdminService.markNotificationRead(user, id);
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read"));
    }

    @DeleteMapping("/notifications/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(@AuthenticationPrincipal User user, @PathVariable Long id) {
        superAdminService.deleteNotification(user, id);
        return ResponseEntity.ok(ApiResponse.ok("Notification deleted"));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> getAuditLogs(
            @AuthenticationPrincipal User user,
            @RequestParam(value = "userId", required = false) String userId,
            @RequestParam(value = "action", required = false) String action,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {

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
