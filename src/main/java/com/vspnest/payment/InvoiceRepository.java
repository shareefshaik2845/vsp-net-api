package com.vspnest.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(Long userId, Long superAdminId);

    List<Invoice> findByBookingIdAndSuperAdminId(Long bookingId, Long superAdminId);

    List<Invoice> findByStatusAndSuperAdminId(Invoice.InvoiceStatus status, Long superAdminId);

    List<Invoice> findBySuperAdminId(Long superAdminId);

    List<Invoice> findBySuperAdminIdOrderByCreatedAtDesc(Long superAdminId);
}
