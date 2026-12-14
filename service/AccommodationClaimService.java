package com.staylo.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.staylo.dto.AccommodationType;
import com.staylo.dto.AdminReviewRequest;
import com.staylo.dto.ClaimResponseDto;
import com.staylo.dto.ClaimSubmissionRequest;
import com.staylo.dto.GenderPreference;
import com.staylo.dto.RoomShareOptionDto;
import com.staylo.entity.AccommodationClaim;
import com.staylo.entity.ClaimStatus;
import com.staylo.entity.VerifiedAccommodationProfile;
import com.staylo.exception.ResourceNotFoundException;
import com.staylo.repository.AccommodationClaimRepository;
import com.staylo.repository.VerifiedAccommodationProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Manages owner listing claims and admin approval/rejection publishing into verified accommodation profiles.
 */
@Service
public class AccommodationClaimService {

    private final AccommodationClaimRepository claimRepository;
    private final VerifiedAccommodationProfileRepository verifiedProfileRepository;
    private final ObjectMapper objectMapper;

    public AccommodationClaimService(
            AccommodationClaimRepository claimRepository,
            VerifiedAccommodationProfileRepository verifiedProfileRepository,
            ObjectMapper objectMapper
    ) {
        this.claimRepository = claimRepository;
        this.verifiedProfileRepository = verifiedProfileRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ClaimResponseDto submitClaim(Long ownerUserId, ClaimSubmissionRequest request) {
        String placeId = request.placeId().trim();
        if (request.proposedCategory() == AccommodationType.BOTH) {
            throw new IllegalArgumentException("Please select either PG or HOSTEL as the accommodation category.");
        }
        if (request.proposedGenderPolicy() == GenderPreference.ANY) {
            throw new IllegalArgumentException("Please specify BOYS, GIRLS, or CO_LIVING gender policy.");
        }
        if (request.proposedMinRent() != null && request.proposedMaxRent() != null
                && request.proposedMinRent() > request.proposedMaxRent()) {
            throw new IllegalArgumentException("Minimum monthly rent cannot exceed maximum monthly rent.");
        }
        if (claimRepository.existsByPlaceIdAndOwnerUserIdAndStatus(placeId, ownerUserId, ClaimStatus.PENDING)) {
            throw new IllegalArgumentException("You already have a pending verification claim for this listing.");
        }

        AccommodationClaim claim = new AccommodationClaim();
        claim.setPlaceId(placeId);
        claim.setOwnerUserId(ownerUserId);
        claim.setSubmittedBusinessName(request.submittedBusinessName().trim());
        claim.setOfficialPhone(request.officialPhone().trim());
        claim.setAlternatePhone(trimOrNull(request.alternatePhone()));
        claim.setOfficialEmail(trimOrNull(request.officialEmail()));
        claim.setProposedCategory(request.proposedCategory());
        claim.setProposedGenderPolicy(request.proposedGenderPolicy());
        claim.setProposedMinRent(request.proposedMinRent());
        claim.setProposedMaxRent(request.proposedMaxRent());
        claim.setProposedRoomTypesJson(writeJson(request.roomTypes()));
        claim.setProposedFacilitiesJson(writeJson(request.facilities()));
        claim.setVerificationNotes(trimOrNull(request.verificationNotes()));
        claim.setStatus(ClaimStatus.PENDING);

        return toDto(claimRepository.save(claim));
    }

    @Transactional(readOnly = true)
    public List<ClaimResponseDto> getMyClaims(Long ownerUserId) {
        return claimRepository.findByOwnerUserIdOrderByCreatedAtDesc(ownerUserId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ClaimResponseDto> getClaimsForAdmin(ClaimStatus status) {
        List<AccommodationClaim> claims = status != null
                ? claimRepository.findByStatusOrderByCreatedAtDesc(status)
                : claimRepository.findAllByOrderByCreatedAtDesc();
        return claims.stream().map(this::toDto).toList();
    }

    @Transactional
    public ClaimResponseDto reviewClaim(Long adminUserId, Long claimId, AdminReviewRequest review) {
        if (review.decision() != ClaimStatus.APPROVED && review.decision() != ClaimStatus.REJECTED) {
            throw new IllegalArgumentException("Admin decision must be APPROVED or REJECTED.");
        }
        if (review.decision() == ClaimStatus.REJECTED
                && (review.rejectionReason() == null || review.rejectionReason().isBlank())) {
            throw new IllegalArgumentException("Please provide a rejection reason when rejecting a claim.");
        }

        AccommodationClaim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Accommodation claim not found."));

        claim.setStatus(review.decision());
        claim.setReviewedByAdminId(adminUserId);
        claim.setReviewedAt(Instant.now());
        claim.setRejectionReason(review.decision() == ClaimStatus.REJECTED
                ? review.rejectionReason().trim()
                : null);

        AccommodationClaim saved = claimRepository.save(claim);

        if (review.decision() == ClaimStatus.APPROVED) {
            upsertVerifiedProfile(saved, adminUserId);
        }

        return toDto(saved);
    }

    private void upsertVerifiedProfile(AccommodationClaim claim, Long adminUserId) {
        VerifiedAccommodationProfile profile = verifiedProfileRepository
                .findByPlaceId(claim.getPlaceId())
                .orElseGet(VerifiedAccommodationProfile::new);

        profile.setPlaceId(claim.getPlaceId());
        profile.setClaimId(claim.getId());
        profile.setVerifiedPhone(claim.getOfficialPhone());
        profile.setAlternatePhone(claim.getAlternatePhone());
        profile.setAccommodationCategory(claim.getProposedCategory());
        profile.setGenderPolicy(claim.getProposedGenderPolicy());
        profile.setMinMonthlyRent(claim.getProposedMinRent());
        profile.setMaxMonthlyRent(claim.getProposedMaxRent());
        profile.setRoomTypesJson(claim.getProposedRoomTypesJson());
        profile.setFacilitiesJson(claim.getProposedFacilitiesJson());
        profile.setVerifiedByAdminId(adminUserId);
        profile.setVerifiedAt(Instant.now());

        verifiedProfileRepository.save(profile);
    }

    private ClaimResponseDto toDto(AccommodationClaim entity) {
        return new ClaimResponseDto(
                entity.getId(),
                entity.getPlaceId(),
                entity.getOwnerUserId(),
                entity.getSubmittedBusinessName(),
                entity.getOfficialPhone(),
                entity.getAlternatePhone(),
                entity.getOfficialEmail(),
                entity.getProposedCategory(),
                entity.getProposedGenderPolicy(),
                entity.getProposedMinRent(),
                entity.getProposedMaxRent(),
                readJsonList(entity.getProposedRoomTypesJson(), new TypeReference<>() {}),
                readJsonList(entity.getProposedFacilitiesJson(), new TypeReference<>() {}),
                entity.getVerificationNotes(),
                entity.getStatus(),
                entity.getReviewedByAdminId(),
                entity.getReviewedAt(),
                entity.getRejectionReason(),
                entity.getCreatedAt()
        );
    }

    private String writeJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Unable to serialize claim details.");
        }
    }

    private <T> List<T> readJsonList(String json, TypeReference<List<T>> typeRef) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String trimOrNull(String value) {
        return (value != null && !value.isBlank()) ? value.trim() : null;
    }
}
