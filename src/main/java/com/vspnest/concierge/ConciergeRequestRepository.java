package com.vspnest.concierge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConciergeRequestRepository extends JpaRepository<ConciergeRequest, Long> {

    List<ConciergeRequest> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<ConciergeRequest> findByStatus(ConciergeRequest.RequestStatus status);
}
