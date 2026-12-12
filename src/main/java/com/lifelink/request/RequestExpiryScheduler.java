package com.lifelink.request;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Flips OPEN requests whose expires_at has passed to EXPIRED. */
@Component
public class RequestExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(RequestExpiryScheduler.class);

    private final RequestRepository requestRepository;

    public RequestExpiryScheduler(RequestRepository requestRepository) {
        this.requestRepository = requestRepository;
    }

    @Scheduled(fixedRateString = "${app.requests.expiry-check-interval-ms}")
    @Transactional
    public void expireOverdueRequests() {
        List<BloodRequest> overdue = requestRepository.findByStatusAndExpiresAtBefore(
                RequestStatus.OPEN, Instant.now());
        if (overdue.isEmpty()) {
            return;
        }
        overdue.forEach(request -> request.setStatus(RequestStatus.EXPIRED));
        log.info("Expired {} overdue request(s)", overdue.size());
    }
}
