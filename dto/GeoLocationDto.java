package com.staylo.dto;

/**
 * Geographic coordinates and resolved address returned by geocoding.
 */
public record GeoLocationDto(
        double latitude,
        double longitude,
        String formattedAddress
) {
}
