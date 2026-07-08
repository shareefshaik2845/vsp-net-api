package com.vspnest.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface CalendarBlockRepository extends JpaRepository<CalendarBlock, Long> {

    List<CalendarBlock> findByPropertyIdOrderByStartDateAsc(Long propertyId);

    @Query("SELECT cb FROM CalendarBlock cb WHERE cb.property.id = :propertyId " +
           "AND cb.startDate <= :endDate AND cb.endDate >= :startDate")
    List<CalendarBlock> findOverlappingBlocks(
            @Param("propertyId") Long propertyId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
