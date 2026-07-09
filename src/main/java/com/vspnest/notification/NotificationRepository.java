package com.vspnest.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(Long userId, Long superAdminId);

    List<Notification> findByUserIdAndIsReadFalseAndSuperAdminIdOrderByCreatedAtDesc(Long userId, Long superAdminId);

    long countByUserIdAndIsReadFalseAndSuperAdminId(Long userId, Long superAdminId);

    List<Notification> findAllBySuperAdminIdOrderByCreatedAtDesc(Long superAdminId);

    long countBySuperAdminId(Long superAdminId);
}
