package com.staylo.client;

import com.staylo.client.GooglePlacesApiModels.PhotoMediaResponse;
import com.staylo.client.GooglePlacesApiModels.PlaceDetailResult;
import com.staylo.client.GooglePlacesApiModels.SearchPlacesResponse;
import com.staylo.config.CacheConfig;
import com.staylo.config.GoogleMapsProperties;
import com.staylo.exception.ExternalApiException;
import com.staylo.exception.ResourceNotFoundException;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Server-side client for Google Places API (New): Text Search, Nearby Search, and Photo Media resolution.
 */
@Component
public class GooglePlacesClient {

    private static final Pattern VALID_PHOTO_NAME =
            Pattern.compile("^places/[A-Za-z0-9_-]+/photos/[A-Za-z0-9_-]+$");

    private static final Pattern VALID_PLACE_ID =
            Pattern.compile("^[A-Za-z0-9_-]{6,255}$");

    private static final String DETAIL_FIELD_MASK = String.join(",",
            "id",
            "displayName",
            "formattedAddress",
            "location",
            "rating",
            "userRatingCount",
            "nationalPhoneNumber",
            "internationalPhoneNumber",
            "websiteUri",
            "googleMapsUri",
            "photos",
            "types",
            "primaryType",
            "businessStatus",
            "regularOpeningHours.weekdayDescriptions",
            "reviews"
    );

    private static final String SEARCH_FIELD_MASK = String.join(",",
            "places.id",
            "places.displayName",
            "places.formattedAddress",
            "places.location",
            "places.rating",
            "places.userRatingCount",
            "places.nationalPhoneNumber",
            "places.internationalPhoneNumber",
            "places.websiteUri",
            "places.googleMapsUri",
            "places.photos",
            "places.types",
            "places.primaryType",
            "places.businessStatus",
            "nextPageToken"
    );

    private static final String NEARBY_FIELD_MASK = String.join(",",
            "places.id",
            "places.displayName",
            "places.formattedAddress",
            "places.location",
            "places.rating",
            "places.userRatingCount",
            "places.nationalPhoneNumber",
            "places.internationalPhoneNumber",
            "places.websiteUri",
            "places.googleMapsUri",
            "places.photos",
            "places.types",
            "places.primaryType",
            "places.businessStatus"
    );

    private final RestClient restClient;
    private final GoogleMapsProperties properties;

    public GooglePlacesClient(RestClient googleMapsRestClient, GoogleMapsProperties properties) {
        this.restClient = googleMapsRestClient;
        this.properties = properties;
    }

    @Cacheable(
            cacheNames = CacheConfig.PLACES_TEXT_CACHE,
            key = "T(String).format('%s|%s|%s|%s|%s', #textQuery, #latitude, #longitude, #radiusMeters, #pageToken)",
            condition = "#textQuery != null && !#textQuery.isBlank()"
    )
    public SearchPlacesResponse searchText(
            String textQuery,
            Double latitude,
            Double longitude,
            Double radiusMeters,
            String pageToken
    ) {
        ensureConfigured();

        Map<String, Object> body = new HashMap<>();
        body.put("textQuery", textQuery);
        body.put("pageSize", 20);
        body.put("languageCode", "en");

        if (latitude != null && longitude != null) {
            double clampedRadius = clampRadius(radiusMeters);
            body.put("locationBias", Map.of(
                    "circle", Map.of(
                            "center", Map.of("latitude", latitude, "longitude", longitude),
                            "radius", clampedRadius
                    )
            ));
        }

        if (pageToken != null && !pageToken.isBlank()) {
            body.put("pageToken", pageToken);
        }

        return executePlacesPost(properties.placesBaseUrl() + "/places:searchText", SEARCH_FIELD_MASK, body);
    }

    public SearchPlacesResponse searchNearby(
            double latitude,
            double longitude,
            double radiusMeters,
            List<String> includedTypes
    ) {
        ensureConfigured();

        Map<String, Object> body = new HashMap<>();
        body.put("maxResultCount", 20);
        body.put("languageCode", "en");
        body.put("locationRestriction", Map.of(
                "circle", Map.of(
                        "center", Map.of("latitude", latitude, "longitude", longitude),
                        "radius", clampRadius(radiusMeters)
                )
        ));

        if (includedTypes != null && !includedTypes.isEmpty()) {
            body.put("includedTypes", includedTypes);
        }

        return executePlacesPost(properties.placesBaseUrl() + "/places:searchNearby", NEARBY_FIELD_MASK, body);
    }

    @Cacheable(cacheNames = CacheConfig.PLACE_DETAIL_CACHE, key = "#placeId", condition = "#placeId != null")
    public PlaceDetailResult getPlaceDetails(String placeId) {
        ensureConfigured();
        if (placeId == null || !VALID_PLACE_ID.matcher(placeId).matches()) {
            throw new IllegalArgumentException("Invalid Google Place ID format.");
        }

        String url = properties.placesBaseUrl() + "/places/" + placeId + "?languageCode=en";
        try {
            PlaceDetailResult result = restClient.get()
                    .uri(url)
                    .header("X-Goog-Api-Key", properties.apiKey())
                    .header("X-Goog-FieldMask", DETAIL_FIELD_MASK)
                    .retrieve()
                    .body(PlaceDetailResult.class);

            if (result == null || result.id() == null) {
                throw new ResourceNotFoundException("Accommodation not found on Google Places for ID: " + placeId);
            }
            return result;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ResourceNotFoundException("Accommodation not found for Place ID: " + placeId);
            }
            throw new ExternalApiException(
                    "Google Place Details API error (" + ex.getStatusCode().value() + ")", ex);
        } catch (RestClientException ex) {
            throw new ExternalApiException("Failed to retrieve place details from Google Places API", ex);
        }
    }

    public String resolvePhotoUri(String photoName, int maxWidthPx) {
        ensureConfigured();
        if (photoName == null || !VALID_PHOTO_NAME.matcher(photoName).matches()) {
            throw new IllegalArgumentException("Invalid Google Place photo resource name.");
        }

        int boundedWidth = Math.max(200, Math.min(maxWidthPx, 1600));
        String url = properties.placesBaseUrl() + "/" + photoName
                + "/media?maxWidthPx=" + boundedWidth + "&skipHttpRedirect=true";

        try {
            PhotoMediaResponse response = restClient.get()
                    .uri(url)
                    .header("X-Goog-Api-Key", properties.apiKey())
                    .retrieve()
                    .body(PhotoMediaResponse.class);

            if (response == null || response.photoUri() == null || response.photoUri().isBlank()) {
                throw new ExternalApiException("Google Places API did not return a valid photo URI.");
            }
            return response.photoUri();
        } catch (RestClientResponseException ex) {
            throw new ExternalApiException(
                    "Google Places Photo API error (" + ex.getStatusCode().value() + ")", ex);
        } catch (RestClientException ex) {
            throw new ExternalApiException("Failed to fetch photo from Google Places API", ex);
        }
    }

    private SearchPlacesResponse executePlacesPost(String url, String fieldMask, Map<String, Object> body) {
        try {
            SearchPlacesResponse response = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Goog-Api-Key", properties.apiKey())
                    .header("X-Goog-FieldMask", fieldMask)
                    .body(body)
                    .retrieve()
                    .body(SearchPlacesResponse.class);

            return response != null ? response : new SearchPlacesResponse(List.of(), null);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 429) {
                throw new ExternalApiException("Google Places API quota limit reached. Please retry shortly.", ex);
            }
            throw new ExternalApiException(
                    "Google Places API error (" + ex.getStatusCode().value() + "): " + ex.getResponseBodyAsString(), ex);
        } catch (RestClientException ex) {
            throw new ExternalApiException("Failed to communicate with Google Places API", ex);
        }
    }

    private void ensureConfigured() {
        if (!properties.isConfigured()) {
            throw new ExternalApiException(
                    "Google Maps server API key is not configured. Set GOOGLE_MAPS_SERVER_API_KEY in your environment.");
        }
    }

    private double clampRadius(Double radiusMeters) {
        if (radiusMeters == null) {
            return 5000.0;
        }
        return Math.max(500.0, Math.min(radiusMeters, 50000.0));
    }
}
