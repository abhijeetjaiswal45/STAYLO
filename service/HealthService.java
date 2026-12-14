package com.staylo.service;

import com.staylo.config.GeoapifyProperties;
import com.staylo.config.GoogleMapsProperties;
import com.staylo.dto.HealthResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * Checks application dependencies (MySQL database connectivity and Geocoding/Places API configuration).
 */
@Service
public class HealthService {

    private final DataSource dataSource;
    private final GoogleMapsProperties googleMapsProperties;
    private final GeoapifyProperties geoapifyProperties;
    private final String placesProvider;

    public HealthService(
            DataSource dataSource,
            GoogleMapsProperties googleMapsProperties,
            GeoapifyProperties geoapifyProperties,
            @Value("${staylo.places-provider:geoapify}") String placesProvider
    ) {
        this.dataSource = dataSource;
        this.googleMapsProperties = googleMapsProperties;
        this.geoapifyProperties = geoapifyProperties;
        this.placesProvider = placesProvider != null ? placesProvider.toUpperCase() : "GEOAPIFY";
    }

    public HealthResponse getHealthStatus() {
        boolean dbConnected = isDatabaseReachable();
        boolean googleConfigured = googleMapsProperties.isConfigured();
        boolean geoapifyConfigured = geoapifyProperties.isConfigured();
        String status = dbConnected ? "UP" : "DEGRADED";
        return new HealthResponse(
                "staylo-backend",
                status,
                dbConnected,
                googleConfigured,
                geoapifyConfigured,
                placesProvider
        );
    }

    private boolean isDatabaseReachable() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(2);
        } catch (Exception ex) {
            return false;
        }
    }
}
