package com.vspnest.pricing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PricingRuleRepository extends JpaRepository<PricingRule, Long> {

    List<PricingRule> findByPropertyIdAndSuperAdminId(Long propertyId, Long superAdminId);

    List<PricingRule> findBySuperAdminId(Long superAdminId);

    long countBySuperAdminId(Long superAdminId);
}
