package com.vspnest.settings;

import com.vspnest.property.Property;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Singleton row (id always 1) holding global system configuration and the
 * "active property" selection used by the Admin multi-property switcher.
 */
@Entity
@Table(name = "app_settings")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AppSettings {

    @Id
    private Integer id;

    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate;

    @Column(name = "deposit_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal depositRate;

    @Column(name = "multi_property_enabled", nullable = false)
    private Boolean multiPropertyEnabled;

    @Column(name = "default_currency", nullable = false, length = 10)
    private String defaultCurrency;

    @Column(nullable = false, length = 50)
    private String timezone;

    @Column(name = "free_cancellation_days", nullable = false)
    private Integer freeCancellationDays;

    @Column(name = "penalty_percent_after", nullable = false)
    private Integer penaltyPercentAfter;

    @Column(name = "no_show_penalty_percent", nullable = false)
    private Integer noShowPenaltyPercent;

    @Column(name = "super_admin_id")
    private Long superAdminId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "active_property_id")
    private Property activeProperty;
}
