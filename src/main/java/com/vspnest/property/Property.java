package com.vspnest.property;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "properties")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Property {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 300)
    private String tagline;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "property_type", nullable = false, length = 50)
    private PropertyType propertyType;

    @Column(length = 300)
    private String location;

    @Column(length = 100)
    private String state;

    @Column(length = 100)
    private String city;

    /** Freeform display category, e.g. mountain, beach, luxury. */
    @Column(length = 50)
    private String category;

    @Column(name = "super_admin_id", nullable = false)
    private Long superAdminId;

    @Column(name = "price_per_night", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    @Column(name = "base_price_weekday", precision = 10, scale = 2)
    private BigDecimal basePriceWeekday;

    @Column(name = "base_price_weekend", precision = 10, scale = 2)
    private BigDecimal basePriceWeekend;

    @Column(name = "extra_guest_charge", nullable = false, precision = 10, scale = 2)
    private BigDecimal extraGuestCharge;

    @Column(name = "cleaning_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal cleaningFee;

    @Column(name = "max_guests", nullable = false)
    private Integer maxGuests;

    @Column(nullable = false)
    private Integer bedrooms;

    @Column(nullable = false)
    private Integer bathrooms;

    @Column(name = "area_sqm", precision = 8, scale = 2)
    private BigDecimal areaSqm;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "is_available", nullable = false)
    private Boolean isAvailable;

    @Column(precision = 2, scale = 1)
    private BigDecimal rating;

    @Column(name = "review_count")
    private Integer reviewCount;

    @Column(columnDefinition = "TEXT")
    private String amenities;

    @Column(name = "house_rules", columnDefinition = "TEXT")
    private String houseRules;

    @Column(name = "check_in_time", length = 10)
    private String checkInTime;

    @Column(name = "check_out_time", length = 10)
    private String checkOutTime;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "property", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<PropertyImage> images;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isActive == null) isActive = true;
        if (isAvailable == null) isAvailable = true;
        if (rating == null) rating = BigDecimal.ZERO;
        if (reviewCount == null) reviewCount = 0;
        if (checkInTime == null) checkInTime = "14:00";
        if (checkOutTime == null) checkOutTime = "11:00";
        if (extraGuestCharge == null) extraGuestCharge = BigDecimal.ZERO;
        if (cleaningFee == null) cleaningFee = BigDecimal.ZERO;
        if (basePriceWeekday == null) basePriceWeekday = pricePerNight;
        if (basePriceWeekend == null) basePriceWeekend = pricePerNight;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum PropertyType {
        VILLA, APARTMENT, PENTHOUSE, CABIN, TREEHOUSE, TENT, ROOM
    }
}
