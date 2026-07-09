package com.vspnest.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(Long userId, Long superAdminId);

    @Query("SELECT a FROM AuditLog a WHERE a.createdAt BETWEEN :start AND :end AND a.superAdminId = :superAdminId ORDER BY a.createdAt DESC")
    List<AuditLog> findByCreatedAtBetweenOrderByCreatedAtDesc(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end, @Param("superAdminId") Long superAdminId);

    @Query("SELECT a FROM AuditLog a WHERE a.action = :action AND a.superAdminId = :superAdminId")
    List<AuditLog> findByAction(@Param("action") String action, @Param("superAdminId") Long superAdminId);

    Page<AuditLog> findBySuperAdminId(Long superAdminId, Pageable pageable);

    long countBySuperAdminId(Long superAdminId);

    Page<AuditLog> findBySuperAdminIdAndUserIdAndActionAndCreatedAtBetweenOrderByCreatedAtDesc(Long superAdminId, Long userId, String action, LocalDateTime from, LocalDateTime to, Pageable pageable);

    Page<AuditLog> findBySuperAdminIdAndCreatedAtBetweenOrderByCreatedAtDesc(Long superAdminId, LocalDateTime from, LocalDateTime to, Pageable pageable);
}
