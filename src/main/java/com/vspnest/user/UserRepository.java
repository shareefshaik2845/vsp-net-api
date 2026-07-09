package com.vspnest.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRoleAndSuperAdminId(Role role, Long superAdminId);

    List<User> findByIsActiveTrueAndSuperAdminId(Long superAdminId);

    List<User> findBySuperAdminId(Long superAdminId);

    @Query("SELECT u FROM User u WHERE u.superAdminId = :superAdminId AND " +
           "(:search IS NULL OR LOWER(u.name) LIKE LOWER(:search) " +
           "OR LOWER(u.email) LIKE LOWER(:search)) " +
           "AND (:role IS NULL OR u.role = :role)")
    Page<User> searchUsers(@Param("search") String search, @Param("role") Role role, @Param("superAdminId") Long superAdminId, Pageable pageable);

    long countByRoleAndSuperAdminId(Role role, Long superAdminId);

    long countByIsActiveTrueAndSuperAdminId(Long superAdminId);

    long countBySuperAdminId(Long superAdminId);
}
