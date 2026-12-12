package com.lifelink.response;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResponseRepository extends JpaRepository<DonorResponse, Long> {

    Page<DonorResponse> findByRequest_IdOrderByRespondedAtDesc(Long requestId, Pageable pageable);

    Page<DonorResponse> findByDonor_UserIdOrderByRespondedAtDesc(Long donorId, Pageable pageable);

    boolean existsByRequest_IdAndDonor_UserId(Long requestId, Long donorId);
}
