package com.staylo.dto;

/**
 * Unified accommodation summary card payload returned by discovery endpoints.
 */
public record AccommodationSummaryDto(
        String placeId,
        String inferredCategory,
        Double distanceKm,
        GooglePlaceDataDto googleData,
        OwnerVerifiedDataDto ownerVerifiedData
) {
}
