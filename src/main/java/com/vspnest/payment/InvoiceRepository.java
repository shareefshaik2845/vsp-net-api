package com.vspnest.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Invoice> findByBookingId(Long bookingId);

    List<Invoice> findByStatus(Invoice.InvoiceStatus status);
}
