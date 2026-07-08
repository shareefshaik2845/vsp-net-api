package com.vspnest.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Payment> findByBookingId(Long bookingId);

    List<Payment> findByPaymentStatus(Payment.PaymentStatus status);
}
