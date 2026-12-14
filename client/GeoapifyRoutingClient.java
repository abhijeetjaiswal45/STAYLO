package com.staylo.client;

import com.staylo.client.GeoapifyApiModels.RoutingResponse;
import com.staylo.config.GeoapifyProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Optional;

/**
 * Optional Geoapify Routing API v1 client for estimating drive duration to nearby landmarks.
 */
@Component
public class GeoapifyRoutingClient {

    private static final Logger log = LoggerFactory.getLogger(GeoapifyRoutingClient.class);

    private final RestClient restClient;
    private final GeoapifyProperties properties;

    public GeoapifyRoutingClient(RestClient googleMapsRestClient, GeoapifyProperties properties) {
        this.restClient = googleMapsRestClient;
        this.properties = properties;
    }

    public Optional<String> estimateDriveDurationText(
            double originLat,
            double originLng,
            double destLat,
            double destLng
    ) {
        if (!properties.isConfigured() || properties.routingBaseUrl() == null || properties.routingBaseUrl().isBlank()) {
            return Optional.empty();
        }

        String waypoints = originLat + "," + originLng + "|" + destLat + "," + destLng;
        URI uri = UriComponentsBuilder.fromUriString(properties.routingBaseUrl())
                .queryParam("waypoints", waypoints)
                .queryParam("mode", "drive")
                .queryParam("apiKey", properties.apiKey())
                .build()
                .encode()
                .toUri();

        try {
            RoutingResponse response = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(RoutingResponse.class);

            if (response != null && response.features() != null && !response.features().isEmpty()) {
                Double seconds = response.features().get(0).properties() != null
                        ? response.features().get(0).properties().time()
                        : null;
                if (seconds != null) {
                    long minutes = Math.max(1, Math.round(seconds / 60.0));
                    return Optional.of(minutes + " min drive");
                }
            }
        } catch (Exception ex) {
            log.debug("Geoapify Routing API unavailable for duration calculation: {}", ex.getMessage());
        }
        return Optional.empty();
    }
}
