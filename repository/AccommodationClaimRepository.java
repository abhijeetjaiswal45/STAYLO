package com.staylo.repository;

import com.staylo.entity.AccommodationClaim;
import com.staylo.entity.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Persistence access for owner listing claims and admin moderation queues.
 */
public interface AccommodationClaimRepository extends JpaRepository<AccommodationClaim, Long> {

    List<AccommodationClaim> findByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);

    List<AccommodationClaim> findByStatusOrderByCreatedAtDesc(ClaimStatus status);

    List<AccommodationClaim> findAllByOrderByCreatedAtDesc();

    boolean existsByPlaceIdAndOwnerUserIdAndStatus(String placeId, Long ownerUserId, ClaimStatus status);
}
