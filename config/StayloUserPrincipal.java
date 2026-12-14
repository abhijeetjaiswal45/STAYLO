package com.staylo.config;

import com.staylo.entity.Role;

/**
 * Authenticated user identity stored in the Spring Security context.
 */
public record StayloUserPrincipal(
        Long userId,
        String email,
        String fullName,
        Role role
) {
}
