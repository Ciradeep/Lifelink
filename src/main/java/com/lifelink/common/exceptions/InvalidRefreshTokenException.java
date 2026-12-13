package com.lifelink.common.exceptions;

/** Missing, unrecognized, expired, reused or CSRF-mismatched refresh token - always mapped to 401. */
public class InvalidRefreshTokenException extends RuntimeException {
    public InvalidRefreshTokenException(String message) {
        super(message);
    }
}
