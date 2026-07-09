package com.vspnest.property;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PropertyRepository extends JpaRepository<Property, Long> {

    List<Property> findByIsActiveTrueAndSuperAdminId(Long superAdminId);

    List<Property> findByPropertyTypeAndSuperAdminId(Property.PropertyType type, Long superAdminId);

    List<Property> findBySuperAdminId(Long superAdminId);

    long countBySuperAdminId(Long superAdminId);

    @Query("SELECT p FROM Property p WHERE p.superAdminId = :superAdminId AND p.isActive = true AND (" +
           "(:search IS NULL OR LOWER(p.name) LIKE LOWER(:search) " +
           "OR LOWER(p.location) LIKE LOWER(:search)) " +
           "AND (:type IS NULL OR p.propertyType = :type) " +
           "AND (:minPrice IS NULL OR p.pricePerNight >= :minPrice) " +
           "AND (:maxPrice IS NULL OR p.pricePerNight <= :maxPrice) " +
           "AND (:minGuests IS NULL OR p.maxGuests >= :minGuests))")
    List<Property> searchProperties(
            @Param("search") String search,
            @Param("type") Property.PropertyType type,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("minGuests") Integer minGuests,
            @Param("superAdminId") Long superAdminId);
}
