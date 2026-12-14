package com.staylo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized configuration properties for JWT signing and token expiration.
 */
@ConfigurationProperties(prefix = "staylo.jwt")
public record JwtProperties(
        String secret,
        long expirationMs
) {
}
