package com.staylo.dto;

import java.util.List;

/**
 * Live business fields sourced strictly from Google Places API (New).
 * Phone numbers, ratings, review counts, and addresses are never fabricated.
 */
public record GooglePlaceDataDto(
        String placeId,
        String name,
        String formattedAddress,
        Double latitude,
        Double longitude,
        Double rating,
        Integer userRatingCount,
        String phoneNumber,
        String websiteUri,
        String googleMapsUri,
        String directionsUri,
        List<String> types,
        List<PhotoDto> photos,
        String businessStatus
) {
}
