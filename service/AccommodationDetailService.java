package com.staylo.service;

import com.staylo.client.GeoapifyApiModels.PlaceFeature;
import com.staylo.client.GeoapifyApiModels.PlaceProperties;
import com.staylo.client.GeoapifyPlacesClient;
import com.staylo.client.GeoapifyRoutingClient;
import com.staylo.client.GooglePlacesApiModels.PlaceDetailResult;
import com.staylo.client.GooglePlacesApiModels.PlaceResult;
import com.staylo.client.GooglePlacesApiModels.PlaceReview;
import com.staylo.client.GooglePlacesApiModels.SearchPlacesResponse;
import com.staylo.client.GooglePlacesClient;
import com.staylo.client.GoogleRoutesClient;
import com.staylo.dto.AccommodationDetailDto;
import com.staylo.dto.ContactInfoDto;
import com.staylo.dto.GooglePlaceDetailDto;
import com.staylo.dto.GoogleReviewDto;
import com.staylo.dto.NearbyLandmarkDto;
import com.staylo.dto.OwnerVerifiedDataDto;
import com.staylo.entity.VerifiedAccommodationProfile;
import com.staylo.repository.VerifiedAccommodationProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Retrieves full accommodation details from Geoapify (default) or Google Places,
 * discovers nearby colleges/transit landmarks, and merges verified owner information.
 */
@Service
public class AccommodationDetailService {

    private static final Logger log = LoggerFactory.getLogger(AccommodationDetailService.class);
    private static final String GEOAPIFY_LANDMARK_CATEGORIES =
            "education.university,education.college,education.school,public_transport.train,public_transport.bus,public_transport.subway";
    private static final List<String> GOOGLE_LANDMARK_TYPES = List.of(
            "university",
            "school",
            "train_station",
            "bus_station",
            "subway_station",
            "transit_station"
    );

    private final GeoapifyPlacesClient geoapifyPlacesClient;
    private final GeoapifyRoutingClient geoapifyRoutingClient;
    private final GooglePlacesClient googlePlacesClient;
    private final GoogleRoutesClient googleRoutesClient;
    private final VerifiedAccommodationProfileRepository verifiedProfileRepository;
    private final AccommodationMapper mapper;
    private final String placesProvider;

    public AccommodationDetailService(
            GeoapifyPlacesClient geoapifyPlacesClient,
            GeoapifyRoutingClient geoapifyRoutingClient,
            GooglePlacesClient googlePlacesClient,
            GoogleRoutesClient googleRoutesClient,
            VerifiedAccommodationProfileRepository verifiedProfileRepository,
            AccommodationMapper mapper,
            @Value("${staylo.places-provider:geoapify}") String placesProvider
    ) {
        this.geoapifyPlacesClient = geoapifyPlacesClient;
        this.geoapifyRoutingClient = geoapifyRoutingClient;
        this.googlePlacesClient = googlePlacesClient;
        this.googleRoutesClient = googleRoutesClient;
        this.verifiedProfileRepository = verifiedProfileRepository;
        this.mapper = mapper;
        this.placesProvider = placesProvider != null ? placesProvider : "geoapify";
    }

    public AccommodationDetailDto getAccommodationDetails(String placeId) {
        if ("google".equalsIgnoreCase(placesProvider)) {
            return getDetailsFromGoogle(placeId);
        }
        return getDetailsFromGeoapify(placeId);
    }

    private AccommodationDetailDto getDetailsFromGeoapify(String placeId) {
        PlaceFeature feature = geoapifyPlacesClient.getPlaceDetails(placeId);
        VerifiedAccommodationProfile verifiedProfile = verifiedProfileRepository.findByPlaceId(placeId).orElse(null);

        GooglePlaceDetailDto placeData = mapper.toGeoapifyDetailDto(feature);
        OwnerVerifiedDataDto ownerVerified = mapper.toOwnerVerifiedDto(verifiedProfile);
        ContactInfoDto contactInfo = buildContactInfo(
                placeData.phoneNumber(),
                placeData.googleMapsUri(),
                ownerVerified,
                "GEOAPIFY_OSM",
                "Owner contact number is currently unavailable in OpenStreetMap / Geoapify for this listing."
        );

        String inferredCategory = ownerVerified != null && ownerVerified.category() != null
                ? ownerVerified.category()
                : mapper.inferCategory(placeData.name(), placeData.types());

        List<NearbyLandmarkDto> nearbyLandmarks = fetchGeoapifyNearbyLandmarks(
                placeData.latitude(),
                placeData.longitude()
        );

        return new AccommodationDetailDto(
                placeData.placeId() != null ? placeData.placeId() : placeId,
                inferredCategory,
                placeData,
                ownerVerified,
                contactInfo,
                nearbyLandmarks
        );
    }

    private AccommodationDetailDto getDetailsFromGoogle(String placeId) {
        PlaceDetailResult detail = googlePlacesClient.getPlaceDetails(placeId);
        VerifiedAccommodationProfile verifiedProfile = verifiedProfileRepository.findByPlaceId(placeId).orElse(null);

        Double lat = detail.location() != null ? detail.location().latitude() : null;
        Double lng = detail.location() != null ? detail.location().longitude() : null;
        String name = detail.displayName() != null ? detail.displayName().text() : "Unnamed Accommodation";
        String googlePhone = mapper.firstNonBlank(detail.nationalPhoneNumber(), detail.internationalPhoneNumber());
        List<String> types = detail.types() != null ? detail.types() : List.of();

        List<String> weekdayDescriptions = detail.regularOpeningHours() != null
                && detail.regularOpeningHours().weekdayDescriptions() != null
                ? detail.regularOpeningHours().weekdayDescriptions()
                : List.of();

        List<GoogleReviewDto> reviews = mapReviews(detail.reviews());

        GooglePlaceDetailDto googleData = new GooglePlaceDetailDto(
                detail.id(),
                name,
                detail.formattedAddress(),
                lat,
                lng,
                detail.rating(),
                detail.userRatingCount(),
                googlePhone,
                detail.websiteUri(),
                detail.googleMapsUri(),
                mapper.buildDirectionsUri(detail.id(), lat, lng, name),
                types,
                mapper.mapPhotos(detail.photos()),
                weekdayDescriptions,
                reviews,
                detail.businessStatus()
        );

        OwnerVerifiedDataDto ownerVerified = mapper.toOwnerVerifiedDto(verifiedProfile);
        ContactInfoDto contactInfo = buildContactInfo(
                googlePhone,
                detail.googleMapsUri(),
                ownerVerified,
                "GOOGLE_PLACES",
                "Owner contact number is currently unavailable on Google Maps for this listing."
        );

        String inferredCategory = ownerVerified != null && ownerVerified.category() != null
                ? ownerVerified.category()
                : mapper.inferCategory(name, types);

        List<NearbyLandmarkDto> nearbyLandmarks = fetchGoogleNearbyLandmarks(lat, lng);

        return new AccommodationDetailDto(
                detail.id(),
                inferredCategory,
                googleData,
                ownerVerified,
                contactInfo,
                nearbyLandmarks
        );
    }

    private ContactInfoDto buildContactInfo(
            String providerPhone,
            String externalMapUri,
            OwnerVerifiedDataDto ownerVerified,
            String providerSourceLabel,
            String unavailableMessage
    ) {
        if (ownerVerified != null && ownerVerified.verifiedPhone() != null && !ownerVerified.verifiedPhone().isBlank()) {
            return new ContactInfoDto(
                    true,
                    ownerVerified.verifiedPhone(),
                    ownerVerified.alternatePhone(),
                    "OWNER_VERIFIED",
                    null,
                    externalMapUri,
                    false
            );
        }

        if (providerPhone != null && !providerPhone.isBlank()) {
            return new ContactInfoDto(
                    true,
                    providerPhone,
                    null,
                    providerSourceLabel,
                    null,
                    externalMapUri,
                    true
            );
        }

        return new ContactInfoDto(
                false,
                null,
                null,
                "UNAVAILABLE",
                unavailableMessage,
                externalMapUri,
                true
        );
    }

    private List<NearbyLandmarkDto> fetchGeoapifyNearbyLandmarks(Double lat, Double lng) {
        if (lat == null || lng == null) {
            return List.of();
        }
        try {
            List<PlaceFeature> features = geoapifyPlacesClient.searchPlaces(
                    GEOAPIFY_LANDMARK_CATEGORIES, lat, lng, 5000.0, 15);
            List<NearbyLandmarkDto> landmarks = features.stream()
                    .filter(f -> mapper.extractGeoapifyLat(f) != null && mapper.extractGeoapifyLng(f) != null)
                    .map(f -> toGeoapifyNearbyLandmark(f, lat, lng))
                    .sorted(Comparator.comparing(NearbyLandmarkDto::distanceKm))
                    .limit(10)
                    .toList();
            return enrichTopLandmarkDurations(landmarks, lat, lng, true);
        } catch (Exception ex) {
            log.warn("Unable to load Geoapify nearby landmarks: {}", ex.getMessage());
            return List.of();
        }
    }

    private NearbyLandmarkDto toGeoapifyNearbyLandmark(PlaceFeature feature, double originLat, double originLng) {
        PlaceProperties props = feature.properties();
        double pLat = mapper.extractGeoapifyLat(feature);
        double pLng = mapper.extractGeoapifyLng(feature);
        double distanceKm = DistanceCalculator.haversineKm(originLat, originLng, pLat, pLng);
        String name = mapper.firstNonBlank(
                props != null ? props.name() : null,
                props != null ? props.addressLine1() : null
        );
        if (name == null) {
            name = "Nearby Landmark";
        }
        List<String> categories = props != null ? props.categories() : List.of();
        String category = classifyLandmarkCategory(categories);

        return new NearbyLandmarkDto(
                props != null ? props.placeId() : null,
                name,
                category,
                props != null ? props.formatted() : null,
                distanceKm,
                null,
                pLat,
                pLng,
                mapper.buildOsmMapUri(pLat, pLng)
        );
    }

    private List<NearbyLandmarkDto> fetchGoogleNearbyLandmarks(Double lat, Double lng) {
        if (lat == null || lng == null) {
            return List.of();
        }
        try {
            SearchPlacesResponse nearby = googlePlacesClient.searchNearby(lat, lng, 5000.0, GOOGLE_LANDMARK_TYPES);
            if (nearby == null || nearby.places() == null) {
                return List.of();
            }

            List<NearbyLandmarkDto> landmarks = nearby.places().stream()
                    .filter(p -> p.location() != null)
                    .map(p -> toGoogleNearbyLandmark(p, lat, lng))
                    .sorted(Comparator.comparing(NearbyLandmarkDto::distanceKm))
                    .limit(10)
                    .toList();

            return enrichTopLandmarkDurations(landmarks, lat, lng, false);
        } catch (Exception ex) {
            log.warn("Unable to load nearby landmarks: {}", ex.getMessage());
            return List.of();
        }
    }

    private List<NearbyLandmarkDto> enrichTopLandmarkDurations(
            List<NearbyLandmarkDto> landmarks,
            double originLat,
            double originLng,
            boolean useGeoapify
    ) {
        if (landmarks.isEmpty()) {
            return landmarks;
        }
        List<NearbyLandmarkDto> enriched = new ArrayList<>(landmarks.size());
        for (int i = 0; i < landmarks.size(); i++) {
            NearbyLandmarkDto item = landmarks.get(i);
            if (i < 3 && item.latitude() != null && item.longitude() != null) {
                Optional<String> duration = useGeoapify
                        ? geoapifyRoutingClient.estimateDriveDurationText(originLat, originLng, item.latitude(), item.longitude())
                        : googleRoutesClient.estimateDriveDurationText(originLat, originLng, item.latitude(), item.longitude());
                enriched.add(new NearbyLandmarkDto(
                        item.placeId(),
                        item.name(),
                        item.category(),
                        item.formattedAddress(),
                        item.distanceKm(),
                        duration.orElse(null),
                        item.latitude(),
                        item.longitude(),
                        item.googleMapsUri()
                ));
            } else {
                enriched.add(item);
            }
        }
        return enriched;
    }

    private NearbyLandmarkDto toGoogleNearbyLandmark(PlaceResult place, double originLat, double originLng) {
        double pLat = place.location().latitude();
        double pLng = place.location().longitude();
        double distanceKm = DistanceCalculator.haversineKm(originLat, originLng, pLat, pLng);
        String name = place.displayName() != null ? place.displayName().text() : "Landmark";
        String category = classifyLandmarkCategory(place.types());

        return new NearbyLandmarkDto(
                place.id(),
                name,
                category,
                place.formattedAddress(),
                distanceKm,
                null,
                pLat,
                pLng,
                place.googleMapsUri()
        );
    }

    private String classifyLandmarkCategory(List<String> types) {
        if (types == null) {
            return "LANDMARK";
        }
        if (types.contains("university") || types.contains("school")
                || types.contains("education.university") || types.contains("education.college")
                || types.contains("education.school")) {
            return "COLLEGE / UNIVERSITY";
        }
        if (types.contains("train_station") || types.contains("subway_station")
                || types.contains("public_transport.train") || types.contains("public_transport.subway")) {
            return "RAILWAY / METRO";
        }
        if (types.contains("bus_station") || types.contains("transit_station")
                || types.contains("public_transport.bus")) {
            return "BUS / TRANSIT";
        }
        return "LANDMARK";
    }

    private List<GoogleReviewDto> mapReviews(List<PlaceReview> rawReviews) {
        if (rawReviews == null || rawReviews.isEmpty()) {
            return List.of();
        }
        return rawReviews.stream()
                .limit(5)
                .map(r -> new GoogleReviewDto(
                        r.authorAttribution() != null ? r.authorAttribution().displayName() : "Google User",
                        r.rating(),
                        r.relativePublishTimeDescription(),
                        r.text() != null ? r.text().text() : null
                ))
                .toList();
    }
}
