package com.staylo.client;

import com.staylo.client.GooglePlacesApiModels.GeocodingApiResponse;
import com.staylo.client.GooglePlacesApiModels.GeocodingResult;
import com.staylo.config.CacheConfig;
import com.staylo.config.GoogleMapsProperties;
import com.staylo.dto.GeoLocationDto;
import com.staylo.exception.ExternalApiException;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Optional;

/**
 * Client for Google Geocoding API to convert city/landmark strings into coordinates.
 */
@Component
public class GoogleGeocodingClient {

    private final RestClient restClient;
    private final GoogleMapsProperties properties;

    public GoogleGeocodingClient(RestClient googleMapsRestClient, GoogleMapsProperties properties) {
        this.restClient = googleMapsRestClient;
        this.properties = properties;
    }

    @Cacheable(
            cacheNames = CacheConfig.GEOCODE_CACHE,
            key = "#addressQuery == null ? '' : #addressQuery.trim().toLowerCase()",
            condition = "#addressQuery != null && !#addressQuery.isBlank()"
    )
    public Optional<GeoLocationDto> geocode(String addressQuery) {
        if (!properties.isConfigured()) {
            throw new ExternalApiException("Google Maps server API key is not configured.");
        }
        if (addressQuery == null || addressQuery.isBlank()) {
            return Optional.empty();
        }

        URI uri = UriComponentsBuilder.fromUriString(properties.geocodingBaseUrl())
                .queryParam("address", addressQuery.trim())
                .queryParam("key", properties.apiKey())
                .build()
                .encode()
                .toUri();

        GeocodingApiResponse response;
        try {
            response = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(GeocodingApiResponse.class);
        } catch (RestClientException ex) {
            throw new ExternalApiException("Failed to reach Google Geocoding API", ex);
        }

        if (response == null) {
            throw new ExternalApiException("Empty response received from Google Geocoding API");
        }

        return switch (response.status()) {
            case "OK" -> extractFirstResult(response);
            case "ZERO_RESULTS" -> Optional.empty();
            case "OVER_DAILY_LIMIT", "OVER_QUERY_LIMIT" ->
                    throw new ExternalApiException("Google Geocoding API quota exceeded. Please try again later.");
            case "REQUEST_DENIED" ->
                    throw new ExternalApiException("Google Geocoding API request denied: "
                            + (response.errorMessage() != null ? response.errorMessage() : "check API key permissions"));
            default -> throw new ExternalApiException("Google Geocoding error (" + response.status() + ")");
        };
    }

    private Optional<GeoLocationDto> extractFirstResult(GeocodingApiResponse response) {
        if (response.results() == null || response.results().isEmpty()) {
            return Optional.empty();
        }
        GeocodingResult first = response.results().get(0);
        if (first.geometry() == null || first.geometry().location() == null) {
            return Optional.empty();
        }
        return Optional.of(new GeoLocationDto(
                first.geometry().location().lat(),
                first.geometry().location().lng(),
                first.formattedAddress()
        ));
    }
}
