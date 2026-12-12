package com.lifelink.auth;

import com.lifelink.auth.dto.LoginRequest;
import com.lifelink.auth.dto.LoginResponse;
import com.lifelink.donor.DonorService;
import com.lifelink.donor.dto.DonorProfileResponse;
import com.lifelink.donor.dto.DonorRegisterRequest;
import com.lifelink.hospital.HospitalService;
import com.lifelink.hospital.dto.HospitalProfileResponse;
import com.lifelink.hospital.dto.HospitalRegisterRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final DonorService donorService;
    private final HospitalService hospitalService;

    public AuthController(AuthService authService, DonorService donorService, HospitalService hospitalService) {
        this.authService = authService;
        this.donorService = donorService;
        this.hospitalService = hospitalService;
    }

    @PostMapping("/register/donor")
    public ResponseEntity<DonorProfileResponse> registerDonor(@Valid @RequestBody DonorRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(donorService.register(request));
    }

    @PostMapping("/register/hospital")
    public ResponseEntity<HospitalProfileResponse> registerHospital(@Valid @RequestBody HospitalRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hospitalService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
