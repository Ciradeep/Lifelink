package com.lifelink.donor;

import com.lifelink.donor.dto.AvailabilityRequest;
import com.lifelink.donor.dto.DonorProfileResponse;
import com.lifelink.donor.dto.DonorUpdateRequest;
import com.lifelink.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/donors")
public class DonorController {

    private final DonorService donorService;

    public DonorController(DonorService donorService) {
        this.donorService = donorService;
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
}
