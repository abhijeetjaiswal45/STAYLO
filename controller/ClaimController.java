package com.staylo.controller;

import com.staylo.config.StayloUserPrincipal;
import com.staylo.dto.ApiResponse;
import com.staylo.dto.ClaimResponseDto;
import com.staylo.dto.ClaimSubmissionRequest;
import com.staylo.service.AccommodationClaimService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints for accommodation owners to claim listings and track verification status.
 */
@RestController
@RequestMapping("/api/accommodations")
public class ClaimController {

    private final AccommodationClaimService claimService;

    public ClaimController(AccommodationClaimService claimService) {
        this.claimService = claimService;
    }

    @PostMapping("/claim")
    public ResponseEntity<ApiResponse<ClaimResponseDto>> submitClaim(
            @AuthenticationPrincipal StayloUserPrincipal principal,
            @Valid @RequestBody ClaimSubmissionRequest request
    ) {
        ClaimResponseDto created = claimService.submitClaim(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Verification claim submitted for admin review", created));
    }

    @GetMapping("/claims/my")
    public ResponseEntity<ApiResponse<List<ClaimResponseDto>>> getMyClaims(
            @AuthenticationPrincipal StayloUserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(claimService.getMyClaims(principal.userId())));
    }
}
