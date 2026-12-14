package com.staylo.dto;

import com.staylo.entity.Role;

/**
 * Public-safe user profile representation returned by auth and profile endpoints.
 */
public record UserProfileDto(
        Long id,
        String fullName,
        String email,
        String phone,
        Role role
) {
}
