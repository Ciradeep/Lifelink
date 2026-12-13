package com.lifelink.auth;

import com.lifelink.auth.dto.LoginRequest;
import com.lifelink.auth.dto.LoginResponse;
import com.lifelink.common.exceptions.InvalidRefreshTokenException;
import com.lifelink.security.CustomUserDetails;
import com.lifelink.security.JwtService;
import com.lifelink.user.User;
import com.lifelink.user.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final RefreshCookieSupport cookieSupport;
    private final UserRepository userRepository;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            RefreshCookieSupport cookieSupport,
            UserRepository userRepository
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.cookieSupport = cookieSupport;
        this.userRepository = userRepository;
    }

    public LoginResponse login(LoginRequest request, HttpServletResponse response) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));

        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        String accessToken = jwtService.generateAccessToken(principal);

        var issued = refreshTokenService.issue(principal.getId());
        cookieSupport.setCookies(response, issued.rawToken(), issued.csrfToken(),
                refreshTokenService.getRefreshTokenExpirationMs());

        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessTokenExpirationMs() / 1000,
                principal.getUser().getRole().name()
        );
    }

    /** Exchanges a valid (unused, unexpired) refresh token for a new access token, rotating the refresh token too. */
    public LoginResponse refresh(String rawRefreshToken, String presentedCsrfToken, HttpServletResponse response) {
        var result = refreshTokenService.rotate(rawRefreshToken, presentedCsrfToken);

        User user = userRepository.findById(result.userId())
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token not recognized"));

        String accessToken = jwtService.generateAccessToken(new CustomUserDetails(user));

        var issued = result.issued();
        cookieSupport.setCookies(response, issued.rawToken(), issued.csrfToken(),
                refreshTokenService.getRefreshTokenExpirationMs());

        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessTokenExpirationMs() / 1000,
                user.getRole().name()
        );
    }

    public void logout(String rawRefreshToken, String presentedCsrfToken, HttpServletResponse response) {
        if (rawRefreshToken != null) {
            refreshTokenService.revoke(rawRefreshToken, presentedCsrfToken);
        }
        cookieSupport.clearCookies(response);
    }
}
