package com.staylo.dto;

import java.util.List;

/**
 * Search execution summary and filtered accommodation listings returned to the frontend.
 */
public record AccommodationSearchResponse(
        String city,
        String locationQuery,
        GeoLocationDto referencePoint,
        int totalDiscovered,
        int totalMatchingFilters,
        List<String> queriesExecuted,
        List<AccommodationSummaryDto> results,
        String provider,
        boolean ratingsAvailable
) {
    public AccommodationSearchResponse(
            String city,
            String locationQuery,
            GeoLocationDto referencePoint,
            int totalDiscovered,
            int totalMatchingFilters,
            List<String> queriesExecuted,
            List<AccommodationSummaryDto> results
    ) {
        this(city, locationQuery, referencePoint, totalDiscovered, totalMatchingFilters, queriesExecuted, results, "GOOGLE", true);
    }
}
