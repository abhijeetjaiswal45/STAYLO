package com.staylo.dto;

import com.staylo.entity.ClaimStatus;

import java.time.Instant;
import java.util.List;

/**
 * Serializable view of an owner claim and its admin moderation status.
 */
public record ClaimResponseDto(
        Long id,
        String placeId,
        Long ownerUserId,
        String submittedBusinessName,
        String officialPhone,
        String alternatePhone,
        String officialEmail,
        AccommodationType proposedCategory,
        GenderPreference proposedGenderPolicy,
        Integer proposedMinRent,
        Integer proposedMaxRent,
        List<RoomShareOptionDto> roomTypes,
        List<String> facilities,
        String verificationNotes,
        ClaimStatus status,
        Long reviewedByAdminId,
        Instant reviewedAt,
        String rejectionReason,
        Instant createdAt
) {
}
