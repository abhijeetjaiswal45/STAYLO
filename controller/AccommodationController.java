package com.staylo.controller;

import com.staylo.dto.AccommodationDetailDto;
import com.staylo.dto.AccommodationSearchRequest;
import com.staylo.dto.AccommodationSearchResponse;
import com.staylo.dto.AccommodationType;
import com.staylo.dto.ApiResponse;
import com.staylo.service.AccommodationDetailService;
import com.staylo.service.AccommodationDiscoveryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/**
 * REST endpoints for discovering PGs and hostels via Google Places API (New).
 */
@RestController
@RequestMapping("/api/accommodations")
@Validated
public class AccommodationController {

    private final AccommodationDiscoveryService discoveryService;
    private final AccommodationDetailService detailService;

    public AccommodationController(
            AccommodationDiscoveryService discoveryService,
            AccommodationDetailService detailService
    ) {
        this.discoveryService = discoveryService;
        this.detailService = detailService;
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<AccommodationSearchResponse>> searchAccommodations(
            @Valid @ModelAttribute AccommodationSearchRequest request
    ) {
        AccommodationSearchResponse result = discoveryService.search(request);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/nearby")
    public ResponseEntity<ApiResponse<AccommodationSearchResponse>> findNearbyAccommodations(
            @RequestParam @DecimalMin("-90.0") @DecimalMax("90.0") double lat,
            @RequestParam @DecimalMin("-180.0") @DecimalMax("180.0") double lng,
            @RequestParam(defaultValue = "5.0") @DecimalMin("0.5") @DecimalMax("50.0") double radiusKm,
            @RequestParam(defaultValue = "BOTH") AccommodationType type,
            @RequestParam(required = false) Double minRating,
            @RequestParam(required = false) Integer minReviews
    ) {
        AccommodationSearchResponse result = discoveryService.findNearby(
                lat, lng, radiusKm, type, minRating, minReviews
        );
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/photos")
    public ResponseEntity<Void> redirectToPlacePhoto(
            @RequestParam @NotBlank String name,
            @RequestParam(defaultValue = "800") int maxWidth
    ) {
        String photoUri = discoveryService.resolvePhotoRedirectUri(name, maxWidth);
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, URI.create(photoUri).toString())
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                .build();
    }

    @GetMapping("/{placeId}")
    public ResponseEntity<ApiResponse<AccommodationDetailDto>> getAccommodationDetails(
            @PathVariable String placeId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(detailService.getAccommodationDetails(placeId)));
    }
}
