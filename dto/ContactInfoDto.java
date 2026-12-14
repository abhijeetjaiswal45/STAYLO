package com.staylo.dto;

/**
 * Transparent contact availability and provenance payload for an accommodation.
 */
public record ContactInfoDto(
        boolean phoneAvailable,
        String primaryPhone,
        String alternatePhone,
        String phoneSource,
        String unavailableMessage,
        String googleMapsProfileUri,
        boolean claimEligible
) {
}
