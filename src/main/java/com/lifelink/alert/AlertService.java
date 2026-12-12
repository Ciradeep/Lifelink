package com.lifelink.alert;

import com.lifelink.alert.dto.AlertSummaryResponse;
import com.lifelink.common.dto.PageResponse;
import com.lifelink.common.exceptions.ConflictException;
import com.lifelink.common.exceptions.ResourceNotFoundException;
import com.lifelink.matching.DistanceService;
import com.lifelink.request.BloodRequest;
import com.lifelink.request.RequestStatus;
import com.lifelink.response.DonorResponse;
import com.lifelink.response.ResponseDecision;
import com.lifelink.response.ResponseRepository;
import com.lifelink.response.dto.ResponseSummaryResponse;
import com.lifelink.websocket.AlertPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertService {

    private final AlertRepository alertRepository;
    private final ResponseRepository responseRepository;
    private final DistanceService distanceService;
    private final AlertPublisher alertPublisher;

    public AlertService(AlertRepository alertRepository, ResponseRepository responseRepository,
                         DistanceService distanceService, AlertPublisher alertPublisher) {
        this.alertRepository = alertRepository;
        this.responseRepository = responseRepository;
        this.distanceService = distanceService;
        this.alertPublisher = alertPublisher;
    }

    @Transactional(readOnly = true)
    public PageResponse<AlertSummaryResponse> listForDonor(Long donorId, RequestStatus status, Pageable pageable) {
        Page<Alert> page = status == null
                ? alertRepository.findByDonor_UserIdOrderByCreatedAtDesc(donorId, pageable)
                : alertRepository.findByDonor_UserIdAndRequest_StatusOrderByCreatedAtDesc(donorId, status, pageable);
        return PageResponse.of(page.map(this::toSummary));
    }

    @Transactional
    public ResponseDecision respond(Long donorId, Long alertId, ResponseDecision decision) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found: " + alertId));
        if (!alert.getDonor().getUserId().equals(donorId)) {
            throw new ResourceNotFoundException("Alert not found: " + alertId);
        }

        BloodRequest request = alert.getRequest();
        if (request.getStatus() != RequestStatus.OPEN) {
            throw new ConflictException("This request is no longer open");
        }
        if (responseRepository.existsByRequest_IdAndDonor_UserId(request.getId(), donorId)) {
            throw new ConflictException("You have already responded to this request");
        }

        DonorResponse response = new DonorResponse(request, alert.getDonor(), decision);
        responseRepository.save(response);
        alertPublisher.publishResponse(request.getId(), ResponseSummaryResponse.from(response));
        return decision;
    }

    /** Also used by RequestService right after an alert is created, to push it live. */
    public AlertSummaryResponse toSummary(Alert alert) {
        BloodRequest request = alert.getRequest();
        double distanceKm = distanceService.distanceKm(
                request.getHospital().getLatitude(), request.getHospital().getLongitude(),
                alert.getDonor().getLatitude(), alert.getDonor().getLongitude());
        boolean canRespond = request.getStatus() == RequestStatus.OPEN
                && !responseRepository.existsByRequest_IdAndDonor_UserId(request.getId(), alert.getDonor().getUserId());

        return new AlertSummaryResponse(
                alert.getId(),
                request.getId(),
                request.getHospital().getName(),
                request.getBloodGroup(),
                request.getUnitsNeeded(),
                Math.round(distanceKm * 10) / 10.0,
                request.getStatus(),
                canRespond,
                alert.getCreatedAt()
        );
    }
}
