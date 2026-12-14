package com.staylo.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/**
 * Jackson data transfer models for Geoapify Geocoding v1, Places v2, Place Details v2, and Routing v1 responses.
 */
public final class GeoapifyApiModels {

    private GeoapifyApiModels() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeocodingResponse(
            List<GeocodingItem> results
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeocodingItem(
            double lat,
            double lon,
            String formatted,
            String city,
            String state,
            String country,
            @JsonProperty("place_id") String placeId
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlacesFeatureCollection(
            List<PlaceFeature> features
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlaceFeature(
            String type,
            PointGeometry geometry,
            PlaceProperties properties
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PointGeometry(
            String type,
            List<Double> coordinates
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlaceProperties(
            @JsonProperty("place_id") String placeId,
            String name,
            String formatted,
            @JsonProperty("address_line1") String addressLine1,
            @JsonProperty("address_line2") String addressLine2,
            Double lat,
            Double lon,
            Double distance,
            List<String> categories,
            String website,
            ContactInfo contact,
            @JsonProperty("opening_hours") String openingHours,
            Datasource datasource
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ContactInfo(
            String phone,
            @JsonProperty("phone_other") List<String> phoneOther,
            String email,
            @JsonProperty("email_other") List<String> emailOther
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Datasource(
            String sourcename,
            String attribution,
            Map<String, Object> raw
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RoutingResponse(
            List<RouteFeature> features
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RouteFeature(
            RouteProperties properties
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RouteProperties(
            Double distance,
            Double time
    ) {
    }
}
