package com.staylo.dto;

import com.staylo.entity.ClaimStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Admin moderation decision payload for reviewing an owner listing claim.
 */
public record AdminReviewRequest(
        @NotNull(message = "Review decision (APPROVED or REJECTED) is required")
        ClaimStatus decision,

        @Size(max = 500, message = "Rejection reason cannot exceed 500 characters")
        String rejectionReason
) {
}
