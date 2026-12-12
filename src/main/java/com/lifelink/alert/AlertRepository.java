package com.lifelink.alert;

import com.lifelink.request.RequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    Page<Alert> findByDonor_UserIdOrderByCreatedAtDesc(Long donorId, Pageable pageable);

    Page<Alert> findByDonor_UserIdAndRequest_StatusOrderByCreatedAtDesc(
            Long donorId, RequestStatus status, Pageable pageable);
}
