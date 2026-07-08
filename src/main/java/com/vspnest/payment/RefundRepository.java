package com.vspnest.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Refund> findByBookingId(Long bookingId);

    List<Refund> findByStatus(Refund.RefundStatus status);
}
