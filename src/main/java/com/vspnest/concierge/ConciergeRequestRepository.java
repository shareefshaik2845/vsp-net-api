package com.vspnest.concierge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConciergeRequestRepository extends JpaRepository<ConciergeRequest, Long> {

    List<ConciergeRequest> findByUserIdAndSuperAdminIdOrderByCreatedAtDesc(Long userId, Long superAdminId);

    List<ConciergeRequest> findByStatusAndSuperAdminId(ConciergeRequest.RequestStatus status, Long superAdminId);

    List<ConciergeRequest> findAllBySuperAdminId(Long superAdminId);

    List<ConciergeRequest> findByAssignedStaffIdAndSuperAdminId(Long assignedStaffId, Long superAdminId);

    List<ConciergeRequest> findByAssignedStaffIdAndSuperAdminIdAndStatus(
            Long assignedStaffId, Long superAdminId, ConciergeRequest.RequestStatus status);
}
