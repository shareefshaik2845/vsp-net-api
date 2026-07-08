package com.vspnest.coupon;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    Optional<Coupon> findByCode(String code);

    List<Coupon> findByIsActiveTrueAndValidFromBeforeAndValidUntilAfter(
            LocalDateTime now1, LocalDateTime now2);

    List<Coupon> findByIsActive(Boolean isActive);
}
