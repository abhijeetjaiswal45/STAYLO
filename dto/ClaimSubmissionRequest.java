package com.staylo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Owner submission payload for POST /api/accommodations/claim.
 */
public record ClaimSubmissionRequest(
        @NotBlank(message = "Google Place ID is required")
        @Size(max = 255)
        String placeId,

        @NotBlank(message = "Business/Accommodation name is required")
        @Size(max = 255)
        String submittedBusinessName,

        @NotBlank(message = "Official contact phone is required")
        @Pattern(regexp = "^[+0-9\\s()-]{7,25}$", message = "Please enter a valid contact phone number")
        String officialPhone,

        @Pattern(regexp = "^$|^[+0-9\\s()-]{7,25}$", message = "Please enter a valid alternate phone number")
        String alternatePhone,

        @Email(message = "Please enter a valid official email address")
        @Size(max = 190)
        String officialEmail,

        @NotNull(message = "Accommodation category (PG or HOSTEL) is required")
        AccommodationType proposedCategory,

        @NotNull(message = "Gender policy is required")
        GenderPreference proposedGenderPolicy,

        @Min(value = 500, message = "Minimum monthly rent must be at least ₹500")
        Integer proposedMinRent,

        @Min(value = 500, message = "Maximum monthly rent must be at least ₹500")
        Integer proposedMaxRent,

        List<RoomShareOptionDto> roomTypes,

        List<String> facilities,

        @Size(max = 2000, message = "Verification notes cannot exceed 2000 characters")
        String verificationNotes
) {
}
