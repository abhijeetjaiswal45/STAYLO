package com.staylo.repository;

import com.staylo.entity.Favourite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Persistence access for saved user accommodation favourites.
 */
public interface FavouriteRepository extends JpaRepository<Favourite, Long> {

    List<Favourite> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Favourite> findByUserIdAndPlaceId(Long userId, String placeId);

    Optional<Favourite> findByIdAndUserId(Long id, Long userId);
}
