package com.staylo.dto;

import java.time.Instant;

/**
 * Serializable representation of a saved search history entry.
 */
public record SearchHistoryDto(
        Long id,
        String city,
        String location,
        AccommodationType type,
        Double minRating,
        Integer minReviews,
        Double maxDistanceKm,
        Integer minPrice,
        Integer maxPrice,
        GenderPreference gender,
        RoomPreference roomPreference,
        Instant searchedAt
) {
}
