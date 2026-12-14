package com.staylo.dto;

import java.time.Instant;

/**
 * Saved favourite record enriched with live Google Places summary and owner-verified data when reachable.
 */
public record FavouriteDto(
        Long id,
        String placeId,
        AccommodationType accommodationTypeHint,
        String notes,
        Instant savedAt,
        AccommodationSummaryDto accommodation
) {
}
