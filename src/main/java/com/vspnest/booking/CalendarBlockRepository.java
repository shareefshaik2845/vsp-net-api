package com.vspnest.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface CalendarBlockRepository extends JpaRepository<CalendarBlock, Long> {

    List<CalendarBlock> findByPropertyIdAndSuperAdminIdOrderByStartDateAsc(Long propertyId, Long superAdminId);

    List<CalendarBlock> findBySuperAdminId(Long superAdminId);

    long countBySuperAdminId(Long superAdminId);

    @Query("SELECT cb FROM CalendarBlock cb WHERE cb.property.id = :propertyId " +
           "AND cb.superAdminId = :superAdminId " +
           "AND cb.startDate <= :endDate AND cb.endDate >= :startDate")
    List<CalendarBlock> findOverlappingBlocks(
            @Param("propertyId") Long propertyId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("superAdminId") Long superAdminId);
}
