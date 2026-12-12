package com.lifelink.user;

import com.lifelink.security.CustomUserDetails;
import com.lifelink.user.dto.MeResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Generic "who am I" endpoint for any authenticated role. Not part of the
 * role-specific API list, but useful to verify a token end-to-end and later
 * for the frontend to know who's logged in.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal CustomUserDetails principal) {
        User user = principal.getUser();
        return new MeResponse(user.getId(), user.getEmail(), user.getRole().name());
    }
}
