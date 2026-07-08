package com.vspnest.ota;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OTAConfigRepository extends JpaRepository<OTAConfig, Long> {

    Optional<OTAConfig> findByPlatform(OTAConfig.OTAPlatform platform);
}
