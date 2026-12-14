package com.staylo.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Jackson data transfer models for Google Places API (New) and Google Geocoding API responses.
 */
public final class GooglePlacesApiModels {

    private GooglePlacesApiModels() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SearchPlacesResponse(
            List<PlaceResult> places,
            String nextPageToken
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlaceResult(
            String id,
            LocalizedText displayName,
            String formattedAddress,
            LatLng location,
            Double rating,
            Integer userRatingCount,
            String nationalPhoneNumber,
            String internationalPhoneNumber,
            String websiteUri,
            String googleMapsUri,
            List<PlacePhoto> photos,
            List<String> types,
            String primaryType,
            String businessStatus
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlaceDetailResult(
            String id,
            LocalizedText displayName,
            String formattedAddress,
            LatLng location,
            Double rating,
            Integer userRatingCount,
            String nationalPhoneNumber,
            String internationalPhoneNumber,
            String websiteUri,
            String googleMapsUri,
            List<PlacePhoto> photos,
            List<String> types,
            String primaryType,
            String businessStatus,
            OpeningHours regularOpeningHours,
            List<PlaceReview> reviews
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OpeningHours(
            Boolean openNow,
            List<String> weekdayDescriptions
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlaceReview(
            Double rating,
            String relativePublishTimeDescription,
            LocalizedText text,
            AuthorAttribution authorAttribution
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LocalizedText(
            String text,
            String languageCode
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LatLng(
            double latitude,
            double longitude
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlacePhoto(
            String name,
            Integer widthPx,
            Integer heightPx,
            List<AuthorAttribution> authorAttributions
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AuthorAttribution(
            String displayName,
            String uri
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PhotoMediaResponse(
            String name,
            String photoUri
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeocodingApiResponse(
            String status,
            @JsonProperty("error_message") String errorMessage,
            List<GeocodingResult> results
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeocodingResult(
            @JsonProperty("formatted_address") String formattedAddress,
            Geometry geometry
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Geometry(
            GeocodingLocation location
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeocodingLocation(
            double lat,
            double lng
    ) {
    }
}
