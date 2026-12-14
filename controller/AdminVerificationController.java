package com.staylo.controller;

import com.staylo.config.StayloUserPrincipal;
import com.staylo.dto.AdminReviewRequest;
import com.staylo.dto.ApiResponse;
import com.staylo.dto.ClaimResponseDto;
import com.staylo.entity.ClaimStatus;
import com.staylo.service.AccommodationClaimService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin moderation endpoints for approving or rejecting owner accommodation claims.
 */
@RestController
@RequestMapping("/api/admin/claims")
@PreAuthorize("hasRole('ADMIN')")
public class AdminVerificationController {

    private final AccommodationClaimService claimService;

    public AdminVerificationController(AccommodationClaimService claimService) {
        this.claimService = claimService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ClaimResponseDto>>> listClaims(
            @RequestParam(required = false) ClaimStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(claimService.getClaimsForAdmin(status)));
    }

    @PostMapping("/{claimId}/review")
    public ResponseEntity<ApiResponse<ClaimResponseDto>> reviewClaim(
            @AuthenticationPrincipal StayloUserPrincipal principal,
            @PathVariable Long claimId,
            @Valid @RequestBody AdminReviewRequest request
    ) {
        ClaimResponseDto reviewed = claimService.reviewClaim(principal.userId(), claimId, request);
        return ResponseEntity.ok(ApiResponse.ok("Claim review recorded", reviewed));
    }
}
