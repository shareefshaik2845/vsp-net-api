package com.vspnest.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(Long userId, Long superAdminId);

    List<Payment> findByBookingIdAndSuperAdminId(Long bookingId, Long superAdminId);

    List<Payment> findByPaymentStatusAndSuperAdminId(Payment.PaymentStatus status, Long superAdminId);

    List<Payment> findBySuperAdminId(Long superAdminId);
}
