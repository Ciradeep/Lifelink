package com.lifelink.donor;

import com.lifelink.alert.AlertService;
import com.lifelink.alert.dto.AlertSummaryResponse;
import com.lifelink.common.dto.PageResponse;
import com.lifelink.donor.dto.AvailabilityRequest;
import com.lifelink.donor.dto.DonorProfileResponse;
import com.lifelink.donor.dto.DonorUpdateRequest;
import com.lifelink.request.RequestStatus;
import com.lifelink.response.ResponseService;
import com.lifelink.response.dto.DonorResponseHistoryItem;
import com.lifelink.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/donors")
public class DonorController {

    private final DonorService donorService;
    private final AlertService alertService;
    private final ResponseService responseService;

    public DonorController(DonorService donorService, AlertService alertService, ResponseService responseService) {
        this.donorService = donorService;
        this.alertService = alertService;
        this.responseService = responseService;
    }

    @GetMapping("/me")
    public DonorProfileResponse me(@AuthenticationPrincipal CustomUserDetails principal) {
        return donorService.getProfile(principal.getId());
    }

    @PutMapping("/me")
    public DonorProfileResponse updateMe(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody DonorUpdateRequest request
    ) {
        return donorService.updateProfile(principal.getId(), request);
    }

    @PatchMapping("/me/availability")
    public DonorProfileResponse updateAvailability(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody AvailabilityRequest request
    ) {
        return donorService.setAvailability(principal.getId(), request.available());
    }

    @GetMapping("/me/alerts")
    public PageResponse<AlertSummaryResponse> myAlerts(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return alertService.listForDonor(principal.getId(), status, pageable);
    }

    @GetMapping("/me/responses")
    public PageResponse<DonorResponseHistoryItem> myResponses(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("respondedAt").descending());
        return responseService.listForDonor(principal.getId(), pageable);
    }
}
