package com.staylo.controller;

import com.staylo.dto.ApiResponse;
import com.staylo.dto.HealthResponse;
import com.staylo.service.HealthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes service health and readiness endpoints for frontend and infrastructure checks.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<HealthResponse>> checkHealth() {
        return ResponseEntity.ok(ApiResponse.ok(healthService.getHealthStatus()));
    }
}
