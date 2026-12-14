package com.staylo.dto;

/**
 * Nearby college, university, railway station, bus stop, or transit landmark with distance.
 */
public record NearbyLandmarkDto(
        String placeId,
        String name,
        String category,
        String formattedAddress,
        Double distanceKm,
        String travelDurationText,
        Double latitude,
        Double longitude,
        String googleMapsUri
) {
}
