package com.staylo.dto;

/**
 * Individual user review snippet sourced from Google Places API (New).
 */
public record GoogleReviewDto(
        String authorName,
        Double rating,
        String relativeTimeDescription,
        String text
) {
}
