package com.lifelink.hospital;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalRepository extends JpaRepository<Hospital, Long> {

    Page<Hospital> findByApprovalStatus(ApprovalStatus approvalStatus, Pageable pageable);

    long countByApprovalStatus(ApprovalStatus approvalStatus);
}
