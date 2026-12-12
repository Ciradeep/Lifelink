package com.lifelink.auth;

import com.lifelink.auth.dto.LoginRequest;
import com.lifelink.auth.dto.LoginResponse;
import com.lifelink.auth.dto.RegisterRequest;
import com.lifelink.auth.dto.RegisterResponse;
import com.lifelink.user.Role;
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

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register/donor")
    public ResponseEntity<RegisterResponse> registerDonor(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authService.register(request, Role.DONOR);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/register/hospital")
    public ResponseEntity<RegisterResponse> registerHospital(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authService.register(request, Role.HOSPITAL);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
