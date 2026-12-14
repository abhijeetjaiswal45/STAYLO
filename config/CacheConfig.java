package com.staylo.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Short-lived in-memory cache configuration for Google Geocoding and Places API lookups.
 * Keeps transient API responses in memory only (short TTL) to protect quotas without persisting Google data in MySQL.
 */
@Configuration
public class CacheConfig {

    public static final String GEOCODE_CACHE = "geocodeCache";
    public static final String PLACES_TEXT_CACHE = "placesTextCache";
    public static final String PLACE_DETAIL_CACHE = "placeDetailCache";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(
                GEOCODE_CACHE,
                PLACES_TEXT_CACHE,
                PLACE_DETAIL_CACHE
        );
        manager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(500)
                .expireAfterWrite(Duration.ofMinutes(5)));
        return manager;
    }
}
