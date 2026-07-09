package com.vspnest.coupon;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    Optional<Coupon> findByCodeAndSuperAdminId(String code, Long superAdminId);

    @Query("SELECT c FROM Coupon c WHERE c.isActive = true AND c.superAdminId = :superAdminId " +
           "AND c.validFrom <= :now AND c.validUntil >= :now")
    List<Coupon> findActiveBySuperAdminId(@Param("now") LocalDateTime now, @Param("superAdminId") Long superAdminId);

    List<Coupon> findByIsActiveAndSuperAdminId(Boolean isActive, Long superAdminId);

    List<Coupon> findBySuperAdminId(Long superAdminId);

    long countBySuperAdminId(Long superAdminId);
}
