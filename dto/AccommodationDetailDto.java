package com.staylo.dto;

import java.util.List;

/**
 * Full accommodation detail response separating Google-sourced information,
 * owner-verified information, contact provenance, and nearby landmarks.
 */
public record AccommodationDetailDto(
        String placeId,
        String inferredCategory,
        GooglePlaceDetailDto googleData,
        OwnerVerifiedDataDto ownerVerifiedData,
        ContactInfoDto contactInfo,
        List<NearbyLandmarkDto> nearbyLandmarks
) {
}
