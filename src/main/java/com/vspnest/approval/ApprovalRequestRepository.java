package com.vspnest.approval;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequest, Long> {

    List<ApprovalRequest> findByStatusAndSuperAdminId(ApprovalRequest.ApprovalStatus status, Long superAdminId);

    List<ApprovalRequest> findBySuperAdminId(Long superAdminId);

    long countBySuperAdminId(Long superAdminId);
}
