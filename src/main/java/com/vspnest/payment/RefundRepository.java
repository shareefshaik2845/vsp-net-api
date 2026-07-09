package com.vspnest.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(Long userId, Long superAdminId);

    List<Refund> findByBookingIdAndSuperAdminId(Long bookingId, Long superAdminId);

    List<Refund> findByStatusAndSuperAdminId(Refund.RefundStatus status, Long superAdminId);

    List<Refund> findBySuperAdminId(Long superAdminId);
}
