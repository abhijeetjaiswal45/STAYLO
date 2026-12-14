package com.staylo.repository;

import com.staylo.entity.VerifiedAccommodationProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Persistence access for admin-verified owner accommodation details.
 */
public interface VerifiedAccommodationProfileRepository extends JpaRepository<VerifiedAccommodationProfile, Long> {

    Optional<VerifiedAccommodationProfile> findByPlaceId(String placeId);

    List<VerifiedAccommodationProfile> findByPlaceIdIn(Collection<String> placeIds);
}
