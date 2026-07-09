package com.vspnest.property;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    List<Favorite> findByUserIdAndSuperAdminId(Long userId, Long superAdminId);

    Optional<Favorite> findByUserIdAndPropertyIdAndSuperAdminId(Long userId, Long propertyId, Long superAdminId);

    boolean existsByUserIdAndPropertyIdAndSuperAdminId(Long userId, Long propertyId, Long superAdminId);

    void deleteByUserIdAndPropertyIdAndSuperAdminId(Long userId, Long propertyId, Long superAdminId);

    long countByPropertyIdAndSuperAdminId(Long propertyId, Long superAdminId);
}
