package com.staylo.client;

import com.staylo.client.GeoapifyApiModels.GeocodingItem;
import com.staylo.client.GeoapifyApiModels.GeocodingResponse;
import com.staylo.config.CacheConfig;
import com.staylo.config.GeoapifyProperties;
import com.staylo.dto.GeoLocationDto;
import com.staylo.exception.ExternalApiException;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Optional;

/**
 * Client for Geoapify Geocoding API v1 to convert city/landmark strings into coordinates.
 */
@Component
public class GeoapifyGeocodingClient {

    private final RestClient restClient;
    private final GeoapifyProperties properties;

    public GeoapifyGeocodingClient(RestClient googleMapsRestClient, GeoapifyProperties properties) {
        this.restClient = googleMapsRestClient;
        this.properties = properties;
    }

    @Cacheable(
            cacheNames = CacheConfig.GEOCODE_CACHE,
            key = "'geoapify:' + (#addressQuery == null ? '' : #addressQuery.trim().toLowerCase())",
            condition = "#addressQuery != null && !#addressQuery.isBlank()"
    )
    public Optional<GeoLocationDto> geocode(String addressQuery) {
        if (!properties.isConfigured()) {
            throw new ExternalApiException("Geoapify API key is not configured.");
        }
        if (addressQuery == null || addressQuery.isBlank()) {
            return Optional.empty();
        }

        URI uri = UriComponentsBuilder.fromUriString(properties.geocodingBaseUrl())
                .queryParam("text", addressQuery.trim())
                .queryParam("format", "json")
                .queryParam("limit", 1)
                .queryParam("lang", "en")
                .queryParam("apiKey", properties.apiKey())
                .build()
                .encode()
                .toUri();

        GeocodingResponse response;
        try {
            response = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(GeocodingResponse.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 401 || ex.getStatusCode().value() == 403) {
                throw new ExternalApiException("Geoapify Geocoding request denied: check GEOAPIFY_API_KEY permissions.", ex);
            }
            if (ex.getStatusCode().value() == 429) {
                throw new ExternalApiException("Geoapify Geocoding rate limit exceeded. Please retry shortly.", ex);
            }
            throw new ExternalApiException("Geoapify Geocoding API error (" + ex.getStatusCode().value() + ")", ex);
        } catch (RestClientException ex) {
            throw new ExternalApiException("Failed to reach Geoapify Geocoding API", ex);
        }

        if (response == null || response.results() == null || response.results().isEmpty()) {
            return Optional.empty();
        }

        GeocodingItem first = response.results().get(0);
        return Optional.of(new GeoLocationDto(first.lat(), first.lon(), first.formatted()));
    }
}
