package com.staylo.dto;

/**
 * JWT authentication response containing access token and user profile.
 */
public record AuthResponse(
        String token,
        UserProfileDto user
) {
}
