package com.lifelink.auth;

import com.lifelink.common.exceptions.InvalidRefreshTokenException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Issues, rotates and revokes refresh tokens. A raw token is only ever seen
 * by the client that received it - the database holds its SHA-256 hash, so
 * a leaked table dump can't be replayed. Each successful use retires the
 * presented token and mints a new one in its place; a retired token
 * presented again is treated as a theft signal and kills every other active
 * session for that user, not just the one it was stolen from.
 */
@Service
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final long refreshTokenExpirationMs;
    private final RefreshTokenService self;

    // Self-injected through @Lazy so calls to self.revokeAllForUser(...) below go through
    // the Spring AOP proxy instead of a plain in-class method call. That matters here:
    // revokeAllForUser must COMMIT even when the caller immediately throws afterward (the
    // whole point is "kill every session", which a same-transaction rollback would silently
    // undo) - REQUIRES_NEW only takes effect when the call is actually proxied.
    public RefreshTokenService(RefreshTokenRepository repository,
                                @Value("${app.jwt.refresh-token-expiration-ms}") long refreshTokenExpirationMs,
                                @Lazy RefreshTokenService self) {
        this.repository = repository;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
        this.self = self;
    }

    public long getRefreshTokenExpirationMs() {
        return refreshTokenExpirationMs;
    }

    public record IssuedToken(String rawToken, String csrfToken) {
    }

    public record RotationResult(Long userId, IssuedToken issued) {
    }

    @Transactional
    public IssuedToken issue(Long userId) {
        String rawToken = randomToken();
        String csrfToken = randomToken();
        Instant now = Instant.now();
        Instant expiresAt = now.plusMillis(refreshTokenExpirationMs);

        repository.save(new RefreshToken(userId, hash(rawToken), csrfToken, now, expiresAt));
        return new IssuedToken(rawToken, csrfToken);
    }

    /** Validates the presented token + CSRF header, then atomically retires it and issues its replacement. */
    @Transactional
    public RotationResult rotate(String rawToken, String presentedCsrfToken) {
        RefreshToken existing = repository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token not recognized"));

        if (existing.isRevoked()) {
            log.warn("Refresh token reuse detected for user id {} - revoking all sessions", existing.getUserId());
            self.revokeAllForUser(existing.getUserId());
            throw new InvalidRefreshTokenException("Refresh token already used");
        }
        if (existing.isExpired()) {
            throw new InvalidRefreshTokenException("Refresh token expired");
        }
        if (!constantTimeEquals(existing.getCsrfToken(), presentedCsrfToken)) {
            throw new InvalidRefreshTokenException("Refresh token not recognized");
        }

        existing.revoke();
        return new RotationResult(existing.getUserId(), issue(existing.getUserId()));
    }

    /** Logout: a mismatched/garbage token or CSRF value is ignored, never surfaced as an error - logout always "succeeds" client-side. */
    @Transactional
    public void revoke(String rawToken, String presentedCsrfToken) {
        repository.findByTokenHash(hash(rawToken)).ifPresent(token -> {
            if (constantTimeEquals(token.getCsrfToken(), presentedCsrfToken)) {
                token.revoke();
            }
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeAllForUser(Long userId) {
        repository.findByUserIdAndRevokedAtIsNull(userId).forEach(RefreshToken::revoke);
    }

    @Transactional
    public int deleteExpiredOlderThan(Instant cutoff) {
        return repository.deleteByExpiresAtBefore(cutoff);
    }

    private static String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
