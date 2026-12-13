package com.lifelink.auth;

import com.lifelink.auth.dto.LoginRequest;
import com.lifelink.auth.dto.LoginResponse;
import com.lifelink.common.exceptions.InvalidRefreshTokenException;
import com.lifelink.donor.DonorService;
import com.lifelink.donor.dto.DonorProfileResponse;
import com.lifelink.donor.dto.DonorRegisterRequest;
import com.lifelink.hospital.HospitalService;
import com.lifelink.hospital.dto.HospitalProfileResponse;
import com.lifelink.hospital.dto.HospitalRegisterRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final DonorService donorService;
    private final HospitalService hospitalService;
    private final RefreshCookieSupport cookieSupport;

    public AuthController(AuthService authService, DonorService donorService, HospitalService hospitalService,
                           RefreshCookieSupport cookieSupport) {
        this.authService = authService;
        this.donorService = donorService;
        this.hospitalService = hospitalService;
        this.cookieSupport = cookieSupport;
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
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        return ResponseEntity.ok(authService.login(request, response));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            HttpServletRequest request,
            @RequestHeader(value = "X-CSRF-Token", required = false) String csrfHeader,
            HttpServletResponse response
    ) {
        String rawRefreshToken = cookieSupport.readRefreshToken(request)
                .orElseThrow(() -> new InvalidRefreshTokenException("No refresh token present"));
        return ResponseEntity.ok(authService.refresh(rawRefreshToken, csrfHeader, response));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest request,
            @RequestHeader(value = "X-CSRF-Token", required = false) String csrfHeader,
            HttpServletResponse response
    ) {
        String rawRefreshToken = cookieSupport.readRefreshToken(request).orElse(null);
        authService.logout(rawRefreshToken, csrfHeader, response);
        return ResponseEntity.noContent().build();
    }
}
