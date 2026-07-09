package com.vspnest.ota;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "ota_configs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OTAConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 50)
    private OTAPlatform platform;

    @Column(name = "is_connected", nullable = false)
    private Boolean isConnected;

    @Column(name = "api_key_encrypted", columnDefinition = "TEXT")
    private String apiKeyEncrypted;

    @Column(name = "webhook_secret", columnDefinition = "TEXT")
    private String webhookSecret;

    @Column(name = "sync_enabled", nullable = false)
    private Boolean syncEnabled;

    @Column(name = "last_sync_at")
    private LocalDateTime lastSyncAt;

    @Column(name = "super_admin_id")
    private Long superAdminId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isConnected == null) isConnected = false;
        if (syncEnabled == null) syncEnabled = true;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum OTAPlatform {
        AIRBNB, BOOKING_COM, EXPEDIA, AGODA, VRBO
    }
}
