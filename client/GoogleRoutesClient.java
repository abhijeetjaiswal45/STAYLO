package com.staylo.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.staylo.config.GoogleMapsProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Optional Google Routes API client for computing road travel duration between an accommodation and a landmark.
 * Gracefully falls back when the Routes API is not enabled on the configured API key.
 */
@Component
public class GoogleRoutesClient {

    private static final Logger log = LoggerFactory.getLogger(GoogleRoutesClient.class);

    private final RestClient restClient;
    private final GoogleMapsProperties properties;

    public GoogleRoutesClient(RestClient googleMapsRestClient, GoogleMapsProperties properties) {
        this.restClient = googleMapsRestClient;
        this.properties = properties;
    }

    public Optional<String> estimateDriveDurationText(
            double originLat,
            double originLng,
            double destLat,
            double destLng
    ) {
        if (!properties.isConfigured() || properties.routesBaseUrl() == null || properties.routesBaseUrl().isBlank()) {
            return Optional.empty();
        }

        Map<String, Object> body = Map.of(
                "origin", Map.of("location", Map.of("latLng", Map.of("latitude", originLat, "longitude", originLng))),
                "destination", Map.of("location", Map.of("latLng", Map.of("latitude", destLat, "longitude", destLng))),
                "travelMode", "DRIVE"
        );

        try {
            RoutesResponse response = restClient.post()
                    .uri(properties.routesBaseUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Goog-Api-Key", properties.apiKey())
                    .header("X-Goog-FieldMask", "routes.duration")
                    .body(body)
                    .retrieve()
                    .body(RoutesResponse.class);

            if (response != null && response.routes() != null && !response.routes().isEmpty()) {
                return formatSecondsDuration(response.routes().get(0).duration());
            }
        } catch (Exception ex) {
            log.debug("Google Routes API unavailable for duration calculation: {}", ex.getMessage());
        }
        return Optional.empty();
    }

    private Optional<String> formatSecondsDuration(String rawDuration) {
        if (rawDuration == null || !rawDuration.endsWith("s")) {
            return Optional.empty();
        }
        try {
            long seconds = Long.parseLong(rawDuration.substring(0, rawDuration.length() - 1));
            long minutes = Math.max(1, Math.round(seconds / 60.0));
            return Optional.of(minutes + " min drive");
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RoutesResponse(List<RouteItem> routes) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RouteItem(String duration) {
    }
}
