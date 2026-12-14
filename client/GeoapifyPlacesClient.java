package com.staylo.client;

import com.staylo.client.GeoapifyApiModels.PlaceFeature;
import com.staylo.client.GeoapifyApiModels.PlacesFeatureCollection;
import com.staylo.config.CacheConfig;
import com.staylo.config.GeoapifyProperties;
import com.staylo.exception.ExternalApiException;
import com.staylo.exception.ResourceNotFoundException;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Server-side client for Geoapify Places API v2 and Place Details API v2.
 */
@Component
public class GeoapifyPlacesClient {

    private static final Pattern VALID_PLACE_ID = Pattern.compile("^[A-Za-z0-9_.-]{6,255}$");

    private final RestClient restClient;
    private final GeoapifyProperties properties;

    public GeoapifyPlacesClient(RestClient googleMapsRestClient, GeoapifyProperties properties) {
        this.restClient = googleMapsRestClient;
        this.properties = properties;
    }

    @Cacheable(
            cacheNames = CacheConfig.PLACES_TEXT_CACHE,
            key = "T(String).format('geoapify:%s|%s|%s|%s|%s', #categories, #latitude, #longitude, #radiusMeters, #limit)",
            condition = "#categories != null && !#categories.isBlank()"
    )
    public List<PlaceFeature> searchPlaces(
            String categories,
            double latitude,
            double longitude,
            double radiusMeters,
            int limit
    ) {
        ensureConfigured();
        double boundedRadius = Math.max(500.0, Math.min(radiusMeters, 50000.0));
        int boundedLimit = Math.max(1, Math.min(limit, 50));

        // Geoapify circle & proximity expect lon,lat order
        String circleFilter = "circle:" + longitude + "," + latitude + "," + Math.round(boundedRadius);
        String proximityBias = "proximity:" + longitude + "," + latitude;

        URI uri = UriComponentsBuilder.fromUriString(properties.placesBaseUrl())
                .queryParam("categories", categories)
                .queryParam("filter", circleFilter)
                .queryParam("bias", proximityBias)
                .queryParam("limit", boundedLimit)
                .queryParam("lang", "en")
                .queryParam("apiKey", properties.apiKey())
                .build()
                .encode()
                .toUri();

        PlacesFeatureCollection response = executeGet(uri, "Geoapify Places API");
        return response != null && response.features() != null ? response.features() : List.of();
    }

    @Cacheable(
            cacheNames = CacheConfig.PLACE_DETAIL_CACHE,
            key = "'geoapify:' + #placeId",
            condition = "#placeId != null"
    )
    public PlaceFeature getPlaceDetails(String placeId) {
        ensureConfigured();
        if (placeId == null || !VALID_PLACE_ID.matcher(placeId).matches()) {
            throw new IllegalArgumentException("Invalid Place ID format.");
        }

        URI uri = UriComponentsBuilder.fromUriString(properties.placeDetailsBaseUrl())
                .queryParam("id", placeId)
                .queryParam("features", "details")
                .queryParam("lang", "en")
                .queryParam("apiKey", properties.apiKey())
                .build()
                .encode()
                .toUri();

        PlacesFeatureCollection response = executeGet(uri, "Geoapify Place Details API");
        if (response == null || response.features() == null || response.features().isEmpty()) {
            throw new ResourceNotFoundException("Accommodation not found for Place ID: " + placeId);
        }
        return response.features().get(0);
    }

    private PlacesFeatureCollection executeGet(URI uri, String apiLabel) {
        try {
            return restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(PlacesFeatureCollection.class);
        } catch (RestClientResponseException ex) {
            int code = ex.getStatusCode().value();
            if (code == 404) {
                throw new ResourceNotFoundException("Place not found in Geoapify.");
            }
            if (code == 401 || code == 403) {
                throw new ExternalApiException(apiLabel + " access denied: check GEOAPIFY_API_KEY.", ex);
            }
            if (code == 429) {
                throw new ExternalApiException(apiLabel + " rate limit exceeded. Please retry shortly.", ex);
            }
            throw new ExternalApiException(apiLabel + " error (" + code + "): " + ex.getResponseBodyAsString(), ex);
        } catch (RestClientException ex) {
            throw new ExternalApiException("Failed to communicate with " + apiLabel, ex);
        }
    }

    private void ensureConfigured() {
        if (!properties.isConfigured()) {
            throw new ExternalApiException(
                    "Geoapify API key is not configured. Set GEOAPIFY_API_KEY in your environment.");
        }
    }
}
