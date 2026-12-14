package com.staylo.dto;

/**
 * Reports backend service, database, and external Places/Geocoding provider readiness.
 */
public record HealthResponse(
        String service,
        String status,
        boolean databaseConnected,
        boolean googleMapsConfigured,
        boolean geoapifyConfigured,
        String placesProvider
) {
}
