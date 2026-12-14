package com.staylo.service;

import com.staylo.client.GeoapifyApiModels.PlaceFeature;
import com.staylo.client.GeoapifyPlacesClient;
import com.staylo.client.GooglePlacesApiModels.PlaceDetailResult;
import com.staylo.client.GooglePlacesClient;
import com.staylo.dto.AccommodationSummaryDto;
import com.staylo.dto.AccommodationType;
import com.staylo.dto.AddFavouriteRequest;
import com.staylo.dto.FavouriteDto;
import com.staylo.dto.GooglePlaceDataDto;
import com.staylo.dto.OwnerVerifiedDataDto;
import com.staylo.entity.Favourite;
import com.staylo.entity.VerifiedAccommodationProfile;
import com.staylo.exception.ResourceNotFoundException;
import com.staylo.repository.FavouriteRepository;
import com.staylo.repository.VerifiedAccommodationProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Manages user-saved favourite accommodations and enriches them live with Geoapify or Google Places details.
 */
@Service
public class FavouriteService {

    private static final Logger log = LoggerFactory.getLogger(FavouriteService.class);

    private final FavouriteRepository favouriteRepository;
    private final VerifiedAccommodationProfileRepository verifiedProfileRepository;
    private final GeoapifyPlacesClient geoapifyPlacesClient;
    private final GooglePlacesClient googlePlacesClient;
    private final AccommodationMapper mapper;
    private final String placesProvider;

    public FavouriteService(
            FavouriteRepository favouriteRepository,
            VerifiedAccommodationProfileRepository verifiedProfileRepository,
            GeoapifyPlacesClient geoapifyPlacesClient,
            GooglePlacesClient googlePlacesClient,
            AccommodationMapper mapper,
            @Value("${staylo.places-provider:geoapify}") String placesProvider
    ) {
        this.favouriteRepository = favouriteRepository;
        this.verifiedProfileRepository = verifiedProfileRepository;
        this.geoapifyPlacesClient = geoapifyPlacesClient;
        this.googlePlacesClient = googlePlacesClient;
        this.mapper = mapper;
        this.placesProvider = placesProvider != null ? placesProvider : "geoapify";
    }

    @Transactional
    public FavouriteDto addFavourite(Long userId, AddFavouriteRequest request) {
        String placeId = request.placeId().trim();
        Favourite favourite = favouriteRepository.findByUserIdAndPlaceId(userId, placeId)
                .orElseGet(() -> {
                    Favourite created = new Favourite();
                    created.setUserId(userId);
                    created.setPlaceId(placeId);
                    created.setAccommodationTypeHint(request.accommodationTypeHint());
                    created.setNotes(request.notes());
                    return favouriteRepository.save(created);
                });

        VerifiedAccommodationProfile verified = verifiedProfileRepository.findByPlaceId(placeId).orElse(null);
        return toDto(favourite, verified);
    }

    @Transactional(readOnly = true)
    public List<FavouriteDto> getUserFavourites(Long userId) {
        List<Favourite> favourites = favouriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
        if (favourites.isEmpty()) {
            return List.of();
        }

        Set<String> placeIds = favourites.stream().map(Favourite::getPlaceId).collect(Collectors.toSet());
        Map<String, VerifiedAccommodationProfile> verifiedMap = verifiedProfileRepository
                .findByPlaceIdIn(placeIds)
                .stream()
                .collect(Collectors.toMap(
                        VerifiedAccommodationProfile::getPlaceId,
                        Function.identity(),
                        (a, b) -> a
                ));

        return favourites.stream()
                .map(fav -> toDto(fav, verifiedMap.get(fav.getPlaceId())))
                .toList();
    }

    @Transactional
    public void removeFavourite(Long userId, Long favouriteId) {
        Favourite favourite = favouriteRepository.findByIdAndUserId(favouriteId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Saved accommodation not found."));
        favouriteRepository.delete(favourite);
    }

    private FavouriteDto toDto(Favourite favourite, VerifiedAccommodationProfile verifiedProfile) {
        AccommodationSummaryDto summary = hydrateLiveSummary(favourite, verifiedProfile);
        return new FavouriteDto(
                favourite.getId(),
                favourite.getPlaceId(),
                favourite.getAccommodationTypeHint(),
                favourite.getNotes(),
                favourite.getCreatedAt(),
                summary
        );
    }

    private AccommodationSummaryDto hydrateLiveSummary(
            Favourite favourite,
            VerifiedAccommodationProfile verifiedProfile
    ) {
        OwnerVerifiedDataDto ownerVerified = mapper.toOwnerVerifiedDto(verifiedProfile);
        try {
            if (!"google".equalsIgnoreCase(placesProvider)) {
                PlaceFeature feature = geoapifyPlacesClient.getPlaceDetails(favourite.getPlaceId());
                return mapper.toGeoapifySummaryDto(feature, null, verifiedProfile);
            }

            PlaceDetailResult detail = googlePlacesClient.getPlaceDetails(favourite.getPlaceId());
            Double lat = detail.location() != null ? detail.location().latitude() : null;
            Double lng = detail.location() != null ? detail.location().longitude() : null;
            String name = detail.displayName() != null ? detail.displayName().text() : "Saved Accommodation";
            String phone = mapper.firstNonBlank(detail.nationalPhoneNumber(), detail.internationalPhoneNumber());
            List<String> types = detail.types() != null ? detail.types() : List.of();

            GooglePlaceDataDto googleData = new GooglePlaceDataDto(
                    detail.id(),
                    name,
                    detail.formattedAddress(),
                    lat,
                    lng,
                    detail.rating(),
                    detail.userRatingCount(),
                    phone,
                    detail.websiteUri(),
                    detail.googleMapsUri(),
                    mapper.buildDirectionsUri(detail.id(), lat, lng, name),
                    types,
                    mapper.mapPhotos(detail.photos()),
                    detail.businessStatus()
            );

            String category = ownerVerified != null && ownerVerified.category() != null
                    ? ownerVerified.category()
                    : mapper.inferCategory(name, types);

            return new AccommodationSummaryDto(favourite.getPlaceId(), category, null, googleData, ownerVerified);
        } catch (Exception ex) {
            log.debug("Could not hydrate place summary for favourite {}: {}",
                    favourite.getPlaceId(), ex.getMessage());
            String fallbackCategory = favourite.getAccommodationTypeHint() != null
                    && favourite.getAccommodationTypeHint() != AccommodationType.BOTH
                    ? favourite.getAccommodationTypeHint().name()
                    : "PG / HOSTEL";
            return new AccommodationSummaryDto(favourite.getPlaceId(), fallbackCategory, null, null, ownerVerified);
        }
    }
}
