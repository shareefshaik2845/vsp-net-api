package com.vspnest.common;

import com.vspnest.settings.AppSettings;
import com.vspnest.settings.AppSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class TenantSeedService {

    private final AppSettingsRepository appSettingsRepository;

    @Transactional
    public void seedForNewSuperAdmin(Long tenantId) {
        seedAppSettings(tenantId);
    }

    private void seedAppSettings(Long tenantId) {
        if (appSettingsRepository.findBySuperAdminId(tenantId).isPresent()) return;

        appSettingsRepository.save(AppSettings.builder()
                .id(tenantId.intValue())
                .taxRate(new BigDecimal("18.00"))
                .depositRate(new BigDecimal("30.00"))
                .multiPropertyEnabled(true)
                .defaultCurrency("INR")
                .timezone("Asia/Kolkata")
                .freeCancellationDays(7)
                .penaltyPercentAfter(50)
                .noShowPenaltyPercent(100)
                .superAdminId(tenantId)
                .build());
    }
}
