package com.vspnest.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRole(Role role);

    List<User> findByIsActiveTrue();

    @Query("SELECT u FROM User u WHERE " +
           "(:search IS NULL OR LOWER(u.name) LIKE LOWER(:search) " +
           "OR LOWER(u.email) LIKE LOWER(:search)) " +
           "AND (:role IS NULL OR u.role = :role)")
    List<User> searchUsers(@Param("search") String search, @Param("role") Role role);

    long countByRole(Role role);

    long countByIsActiveTrue();
}
