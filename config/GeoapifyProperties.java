package com.staylo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized configuration properties for Geoapify Geocoding, Places, Place Details, and Routing APIs.
 */
@ConfigurationProperties(prefix = "staylo.geoapify")
public record GeoapifyProperties(
        String apiKey,
        String geocodingBaseUrl,
        String placesBaseUrl,
        String placeDetailsBaseUrl,
        String routingBaseUrl
) {
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
