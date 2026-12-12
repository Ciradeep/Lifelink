package com.lifelink.user.dto;

public record MeResponse(
        Long id,
        String email,
        String role
) {
}
