package com.staylo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for POST /api/favourites.
 */
public record AddFavouriteRequest(
        @NotBlank(message = "Google Place ID is required")
        @Size(max = 255)
        String placeId,

        AccommodationType accommodationTypeHint,

        @Size(max = 500, message = "Notes cannot exceed 500 characters")
        String notes
) {
}
