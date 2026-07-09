package com.vspnest.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(Long userId, Long superAdminId);

    List<Booking> findBySuperAdminId(Long superAdminId);

    List<Booking> findBySuperAdminIdAndPropertyId(Long superAdminId, Long propertyId);

    List<Booking> findByPropertyIdAndSuperAdminIdOrderByCreatedAtDesc(Long propertyId, Long superAdminId);

    List<Booking> findByStatusAndSuperAdminId(Booking.BookingStatus status, Long superAdminId);

    @Query("SELECT b FROM Booking b WHERE b.property.id = :propertyId " +
           "AND b.superAdminId = :superAdminId " +
           "AND b.status IN ('CONFIRMED', 'CHECKED_IN', 'PENDING') " +
           "AND b.checkInDate <= :endDate AND b.checkOutDate >= :startDate")
    List<Booking> findOverlappingBookings(
            @Param("propertyId") Long propertyId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("superAdminId") Long superAdminId);

    @Query("SELECT b FROM Booking b WHERE b.superAdminId = :superAdminId " +
           "AND b.status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT') " +
           "AND b.checkOutDate < :date")
    List<Booking> findPastCheckouts(@Param("date") LocalDate date, @Param("superAdminId") Long superAdminId);

    long countByStatusAndSuperAdminId(Booking.BookingStatus status, Long superAdminId);

    long countBySuperAdminId(Long superAdminId);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.property.id = :propertyId " +
           "AND b.superAdminId = :superAdminId AND b.status = :status")
    long countByPropertyIdAndStatus(@Param("propertyId") Long propertyId,
                                     @Param("status") Booking.BookingStatus status,
                                     @Param("superAdminId") Long superAdminId);
}
