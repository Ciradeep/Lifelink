package com.lifelink.hospital;

import com.lifelink.hospital.dto.HospitalProfileResponse;
import com.lifelink.hospital.dto.HospitalUpdateRequest;
import com.lifelink.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hospitals")
public class HospitalController {

    private final HospitalService hospitalService;

    public HospitalController(HospitalService hospitalService) {
        this.hospitalService = hospitalService;
    }

    @GetMapping("/me")
    public HospitalProfileResponse me(@AuthenticationPrincipal CustomUserDetails principal) {
        return hospitalService.getProfile(principal.getId());
    }

    @PutMapping("/me")
    public HospitalProfileResponse updateMe(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody HospitalUpdateRequest request
    ) {
        return hospitalService.updateProfile(principal.getId(), request);
    }
}
