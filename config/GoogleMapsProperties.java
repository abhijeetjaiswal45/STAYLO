package com.staylo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized configuration properties for Google Maps Platform APIs.
 */
@ConfigurationProperties(prefix = "staylo.google-maps")
public record GoogleMapsProperties(
        String apiKey,
        String placesBaseUrl,
        String geocodingBaseUrl,
        String routesBaseUrl
) {
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
