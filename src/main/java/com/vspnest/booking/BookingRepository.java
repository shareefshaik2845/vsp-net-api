package com.vspnest.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Booking> findByPropertyIdOrderByCreatedAtDesc(Long propertyId);

    List<Booking> findByStatus(Booking.BookingStatus status);

    @Query("SELECT b FROM Booking b WHERE b.property.id = :propertyId " +
           "AND b.status IN ('CONFIRMED', 'CHECKED_IN', 'PENDING') " +
           "AND b.checkInDate <= :endDate AND b.checkOutDate >= :startDate")
    List<Booking> findOverlappingBookings(
            @Param("propertyId") Long propertyId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("SELECT b FROM Booking b WHERE b.status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT') " +
           "AND b.checkOutDate < :date")
    List<Booking> findPastCheckouts(@Param("date") LocalDate date);

    long countByStatus(Booking.BookingStatus status);

    long countByPropertyIdAndStatus(Long propertyId, Booking.BookingStatus status);
}
