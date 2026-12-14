package com.staylo.dto;

/**
 * Verified room sharing availability and monthly rent for a specific occupancy tier.
 */
public record RoomShareOptionDto(
        RoomPreference roomType,
        Integer monthlyRent,
        boolean available
) {
}
