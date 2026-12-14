package com.staylo.dto;

import java.util.List;

/**
 * Accommodation details independently submitted by owners and verified by Staylo admins.
 * Kept separate from Google-sourced fields for data provenance transparency.
 */
public record OwnerVerifiedDataDto(
        boolean verified,
        String verifiedPhone,
        String alternatePhone,
        String category,
        String genderPolicy,
        Integer minMonthlyRent,
        Integer maxMonthlyRent,
        List<RoomShareOptionDto> roomTypes,
        List<String> facilities
) {
}
