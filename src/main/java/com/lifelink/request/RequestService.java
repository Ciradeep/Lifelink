package com.lifelink.request;

import com.lifelink.alert.Alert;
import com.lifelink.alert.AlertRepository;
import com.lifelink.alert.AlertService;
import com.lifelink.alert.dto.AlertSummaryResponse;
import com.lifelink.common.exceptions.ConflictException;
import com.lifelink.common.exceptions.HospitalNotApprovedException;
import com.lifelink.common.exceptions.ResourceNotFoundException;
import com.lifelink.donor.Donor;
import com.lifelink.hospital.ApprovalStatus;
import com.lifelink.hospital.Hospital;
import com.lifelink.hospital.HospitalRepository;
import com.lifelink.matching.MatchingService;
import com.lifelink.notification.EmailNotificationService;
import com.lifelink.request.dto.CreateRequestRequest;
import com.lifelink.request.dto.RequestResponse;
import com.lifelink.websocket.AlertPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class RequestService {

    private final RequestRepository requestRepository;
    private final HospitalRepository hospitalRepository;
    private final AlertRepository alertRepository;
    private final AlertService alertService;
    private final MatchingService matchingService;
    private final AlertPublisher alertPublisher;
    private final EmailNotificationService emailNotificationService;
    private final BigDecimal defaultRadiusKm;
    private final int defaultTtlHours;

    public RequestService(
            RequestRepository requestRepository,
            HospitalRepository hospitalRepository,
            AlertRepository alertRepository,
            AlertService alertService,
            MatchingService matchingService,
            AlertPublisher alertPublisher,
            EmailNotificationService emailNotificationService,
            @Value("${app.matching.default-radius-km}") BigDecimal defaultRadiusKm,
            @Value("${app.requests.default-ttl-hours}") int defaultTtlHours
    ) {
        this.requestRepository = requestRepository;
        this.hospitalRepository = hospitalRepository;
        this.alertRepository = alertRepository;
        this.alertService = alertService;
        this.matchingService = matchingService;
        this.alertPublisher = alertPublisher;
        this.emailNotificationService = emailNotificationService;
        this.defaultRadiusKm = defaultRadiusKm;
        this.defaultTtlHours = defaultTtlHours;
    }

    @Transactional
    public RequestResponse create(Long hospitalId, CreateRequestRequest req) {
        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found: " + hospitalId));
        if (hospital.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new HospitalNotApprovedException();
        }

        BigDecimal radiusKm = req.radiusKm() != null ? req.radiusKm() : defaultRadiusKm;
        int ttlHours = req.expiresInHours() != null ? req.expiresInHours() : defaultTtlHours;
        Instant expiresAt = Instant.now().plus(ttlHours, ChronoUnit.HOURS);

        BloodRequest request = new BloodRequest(hospital, req.bloodGroup(), req.unitsNeeded(),
                radiusKm, req.notes(), expiresAt);
        BloodRequest saved = requestRepository.save(request);

        List<Donor> matches = matchingService.findMatchingDonors(saved);
        List<Alert> alerts = matches.stream().map(donor -> new Alert(saved, donor)).toList();
        alertRepository.saveAll(alerts);

        for (Alert alert : alerts) {
            String donorEmail = alert.getDonor().getUser().getEmail();
            AlertSummaryResponse summary = alertService.toSummary(alert);
            alertPublisher.publishAlert(donorEmail, summary);
            emailNotificationService.sendAlertEmail(donorEmail, summary);
        }

        return RequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public RequestResponse getOwned(Long hospitalId, Long requestId) {
        return RequestResponse.from(findOwnedOrThrow(hospitalId, requestId));
    }

    @Transactional(readOnly = true)
    public Page<RequestResponse> listMine(Long hospitalId, RequestStatus status, Pageable pageable) {
        Page<BloodRequest> page = status == null
                ? requestRepository.findByHospital_UserId(hospitalId, pageable)
                : requestRepository.findByHospital_UserIdAndStatus(hospitalId, status, pageable);
        return page.map(RequestResponse::from);
    }

    @Transactional
    public RequestResponse close(Long hospitalId, Long requestId, RequestStatus newStatus) {
        if (newStatus != RequestStatus.FULFILLED && newStatus != RequestStatus.CANCELLED) {
            throw new IllegalArgumentException("status must be FULFILLED or CANCELLED");
        }
        BloodRequest request = findOwnedOrThrow(hospitalId, requestId);
        if (request.getStatus() != RequestStatus.OPEN) {
            throw new ConflictException("Request is already " + request.getStatus());
        }
        request.setStatus(newStatus);
        return RequestResponse.from(request);
    }

    /** Also used by ResponseService to check ownership before listing a request's responses. */
    @Transactional(readOnly = true)
    public BloodRequest findOwnedOrThrow(Long hospitalId, Long requestId) {
        BloodRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found: " + requestId));
        if (!request.getHospital().getUserId().equals(hospitalId)) {
            throw new ResourceNotFoundException("Request not found: " + requestId);
        }
        return request;
    }
}
