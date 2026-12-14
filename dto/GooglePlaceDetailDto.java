package com.staylo.dto;

import java.util.List;

/**
 * Extended accommodation details sourced live from Google Places API (New).
 */
public record GooglePlaceDetailDto(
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
        List<String> weekdayDescriptions,
        List<GoogleReviewDto> reviews,
        String businessStatus
) {
}
