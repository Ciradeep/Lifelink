package com.lifelink.request;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface RequestRepository extends JpaRepository<BloodRequest, Long> {

    Page<BloodRequest> findByHospital_UserId(Long hospitalId, Pageable pageable);

    Page<BloodRequest> findByHospital_UserIdAndStatus(Long hospitalId, RequestStatus status, Pageable pageable);

    List<BloodRequest> findByStatusAndExpiresAtBefore(RequestStatus status, Instant instant);
}
