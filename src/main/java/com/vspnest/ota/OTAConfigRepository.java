package com.vspnest.ota;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OTAConfigRepository extends JpaRepository<OTAConfig, Long> {

    Optional<OTAConfig> findByPlatformAndSuperAdminId(OTAConfig.OTAPlatform platform, Long superAdminId);

    List<OTAConfig> findBySuperAdminId(Long superAdminId);
}
