package com.staylo.service;

import com.staylo.client.GeoapifyApiModels.PlaceFeature;
import com.staylo.client.GeoapifyGeocodingClient;
import com.staylo.client.GeoapifyPlacesClient;
import com.staylo.client.GoogleGeocodingClient;
import com.staylo.client.GooglePlacesApiModels.PlaceResult;
import com.staylo.client.GooglePlacesApiModels.SearchPlacesResponse;
import com.staylo.client.GooglePlacesClient;
import com.staylo.dto.AccommodationSearchRequest;
import com.staylo.dto.AccommodationSearchResponse;
import com.staylo.dto.AccommodationSummaryDto;
import com.staylo.dto.AccommodationType;
import com.staylo.dto.GenderPreference;
import com.staylo.dto.GeoLocationDto;
import com.staylo.dto.GooglePlaceDataDto;
import com.staylo.dto.OwnerVerifiedDataDto;
import com.staylo.dto.RoomPreference;
import com.staylo.dto.SortOption;
import com.staylo.entity.VerifiedAccommodationProfile;
import com.staylo.exception.ResourceNotFoundException;
import com.staylo.repository.VerifiedAccommodationProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Discovers PG and hostel accommodations via Geoapify (default) or Google Places,
 * enriches with admin-verified owner profiles from MySQL, and applies multi-criteria filtering and sorting.
 */
@Service
public class AccommodationDiscoveryService {

    private static final Logger log = LoggerFactory.getLogger(AccommodationDiscoveryService.class);
    private static final int MAX_PAGES_PER_QUERY = 2;

    private static final String GEOAPIFY_HOSTEL_CATEGORIES = "accommodation.hostel,building.dormitory";
    private static final String GEOAPIFY_PG_AND_HOSTEL_CATEGORIES =
            "accommodation.hostel,accommodation.guest_house,accommodation.apartment,building.dormitory";

    private final GeoapifyGeocodingClient geoapifyGeocodingClient;
    private final GeoapifyPlacesClient geoapifyPlacesClient;
    private final GoogleGeocodingClient googleGeocodingClient;
    private final GooglePlacesClient googlePlacesClient;
    private final VerifiedAccommodationProfileRepository verifiedProfileRepository;
    private final SearchHistoryService searchHistoryService;
    private final AccommodationMapper mapper;
    private final String placesProvider;

    public AccommodationDiscoveryService(
            GeoapifyGeocodingClient geoapifyGeocodingClient,
            GeoapifyPlacesClient geoapifyPlacesClient,
            GoogleGeocodingClient googleGeocodingClient,
            GooglePlacesClient googlePlacesClient,
            VerifiedAccommodationProfileRepository verifiedProfileRepository,
            SearchHistoryService searchHistoryService,
            AccommodationMapper mapper,
            @Value("${staylo.places-provider:geoapify}") String placesProvider
    ) {
        this.geoapifyGeocodingClient = geoapifyGeocodingClient;
        this.geoapifyPlacesClient = geoapifyPlacesClient;
        this.googleGeocodingClient = googleGeocodingClient;
        this.googlePlacesClient = googlePlacesClient;
        this.verifiedProfileRepository = verifiedProfileRepository;
        this.searchHistoryService = searchHistoryService;
        this.mapper = mapper;
        this.placesProvider = placesProvider != null ? placesProvider : "geoapify";
    }

    public AccommodationSearchResponse search(AccommodationSearchRequest request) {
        if (useGoogleProvider()) {
            return searchWithGoogle(request);
        }
        return searchWithGeoapify(request);
    }

    public AccommodationSearchResponse findNearby(
            double latitude,
            double longitude,
            double radiusKm,
            AccommodationType type,
            Double minRating,
            Integer minReviews
    ) {
        if (useGoogleProvider()) {
            return findNearbyWithGoogle(latitude, longitude, radiusKm, type, minRating, minReviews);
        }
        return findNearbyWithGeoapify(latitude, longitude, radiusKm, type);
    }

    public String resolvePhotoRedirectUri(String photoName, int maxWidthPx) {
        return googlePlacesClient.resolvePhotoUri(photoName, maxWidthPx);
    }

    private boolean useGoogleProvider() {
        return "google".equalsIgnoreCase(placesProvider);
    }

    private AccommodationSearchResponse searchWithGeoapify(AccommodationSearchRequest request) {
        String city = request.getCity().trim();
        String location = request.getLocation() != null ? request.getLocation().trim() : "";
        String geocodeTarget = location.isEmpty() ? city : location + ", " + city;

        GeoLocationDto referencePoint = geoapifyGeocodingClient.geocode(geocodeTarget)
                .or(() -> location.isEmpty() ? java.util.Optional.empty() : geoapifyGeocodingClient.geocode(city))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Could not resolve location coordinates for '" + geocodeTarget + "'."));

        double radiusMeters = request.getMaxDistanceKm() != null
                ? request.getMaxDistanceKm() * 1000.0
                : 10000.0;

        String categories = resolveGeoapifyCategories(request.getType());
        List<String> queriesExecuted = new ArrayList<>();
        queriesExecuted.add("geoapify:places(" + categories + ")");

        Map<String, PlaceFeature> deduplicated = new LinkedHashMap<>();
        List<PlaceFeature> primary = geoapifyPlacesClient.searchPlaces(
                categories,
                referencePoint.latitude(),
                referencePoint.longitude(),
                radiusMeters,
                50
        );
        addGeoapifyFeatures(primary, deduplicated);

        // If OpenStreetMap has sparse specific tags around the area, broaden to general accommodation and filter by PG/hostel keywords
        if (deduplicated.size() < 5) {
            queriesExecuted.add("geoapify:places(accommodation-broad)");
            List<PlaceFeature> broader = geoapifyPlacesClient.searchPlaces(
                    "accommodation",
                    referencePoint.latitude(),
                    referencePoint.longitude(),
                    radiusMeters,
                    50
            );
            broader.stream()
                    .filter(this::looksLikePgOrHostelFeature)
                    .forEach(f -> addGeoapifyFeature(f, deduplicated));
        }

        Map<String, VerifiedAccommodationProfile> verifiedMap = loadVerifiedProfiles(deduplicated.keySet());

        List<AccommodationSummaryDto> summaries = deduplicated.values().stream()
                .map(feature -> mapper.toGeoapifySummaryDto(
                        feature,
                        referencePoint,
                        verifiedMap.get(feature.properties().placeId())))
                .filter(summary -> matchesAllFilters(summary, request, false))
                .sorted(buildComparator(request.getSortBy(), false))
                .toList();

        recordSearchSafely(request);

        return new AccommodationSearchResponse(
                city,
                location.isEmpty() ? null : location,
                referencePoint,
                deduplicated.size(),
                summaries.size(),
                queriesExecuted,
                summaries,
                "GEOAPIFY",
                false
        );
    }

    private AccommodationSearchResponse findNearbyWithGeoapify(
            double latitude,
            double longitude,
            double radiusKm,
            AccommodationType type
    ) {
        GeoLocationDto referencePoint = new GeoLocationDto(latitude, longitude, null);
        double radiusMeters = Math.max(500.0, Math.min(radiusKm * 1000.0, 50000.0));
        String categories = resolveGeoapifyCategories(type);

        Map<String, PlaceFeature> deduplicated = new LinkedHashMap<>();
        addGeoapifyFeatures(
                geoapifyPlacesClient.searchPlaces(categories, latitude, longitude, radiusMeters, 50),
                deduplicated
        );

        Map<String, VerifiedAccommodationProfile> verifiedMap = loadVerifiedProfiles(deduplicated.keySet());

        AccommodationSearchRequest filterCriteria = new AccommodationSearchRequest();
        filterCriteria.setCity("Nearby");
        filterCriteria.setType(type != null ? type : AccommodationType.BOTH);
        filterCriteria.setMaxDistanceKm(radiusKm);
        filterCriteria.setSortBy(SortOption.NEAREST);

        List<AccommodationSummaryDto> results = deduplicated.values().stream()
                .map(feature -> mapper.toGeoapifySummaryDto(
                        feature,
                        referencePoint,
                        verifiedMap.get(feature.properties().placeId())))
                .filter(summary -> matchesAllFilters(summary, filterCriteria, false))
                .sorted(buildComparator(SortOption.NEAREST, false))
                .toList();

        return new AccommodationSearchResponse(
                "Nearby",
                null,
                referencePoint,
                deduplicated.size(),
                results.size(),
                List.of("geoapify:places(" + categories + ")"),
                results,
                "GEOAPIFY",
                false
        );
    }

    private AccommodationSearchResponse searchWithGoogle(AccommodationSearchRequest request) {
        String city = request.getCity().trim();
        String location = request.getLocation() != null ? request.getLocation().trim() : "";
        String geocodeTarget = location.isEmpty() ? city : location + ", " + city;

        GeoLocationDto referencePoint = googleGeocodingClient.geocode(geocodeTarget)
                .or(() -> location.isEmpty() ? java.util.Optional.empty() : googleGeocodingClient.geocode(city))
                .orElse(null);

        double radiusMeters = request.getMaxDistanceKm() != null
                ? request.getMaxDistanceKm() * 1000.0
                : 10000.0;

        List<String> queries = buildDiscoveryQueries(city, location, request.getType(), request.getGender());
        Map<String, PlaceResult> deduplicatedPlaces = new LinkedHashMap<>();

        for (String query : queries) {
            fetchGoogleQueryPages(query, referencePoint, radiusMeters, deduplicatedPlaces);
        }

        Map<String, VerifiedAccommodationProfile> verifiedMap = loadVerifiedProfiles(deduplicatedPlaces.keySet());

        List<AccommodationSummaryDto> summaries = deduplicatedPlaces.values().stream()
                .filter(place -> !"CLOSED_PERMANENTLY".equalsIgnoreCase(place.businessStatus()))
                .map(place -> toGoogleSummaryDto(place, referencePoint, verifiedMap.get(place.id())))
                .filter(summary -> matchesAllFilters(summary, request, true))
                .sorted(buildComparator(request.getSortBy(), true))
                .toList();

        recordSearchSafely(request);

        return new AccommodationSearchResponse(
                city,
                location.isEmpty() ? null : location,
                referencePoint,
                deduplicatedPlaces.size(),
                summaries.size(),
                queries,
                summaries,
                "GOOGLE",
                true
        );
    }

    private AccommodationSearchResponse findNearbyWithGoogle(
            double latitude,
            double longitude,
            double radiusKm,
            AccommodationType type,
            Double minRating,
            Integer minReviews
    ) {
        GeoLocationDto referencePoint = new GeoLocationDto(latitude, longitude, null);
        double radiusMeters = Math.max(500.0, Math.min(radiusKm * 1000.0, 50000.0));

        SearchPlacesResponse nearbyResponse = googlePlacesClient.searchNearby(
                latitude,
                longitude,
                radiusMeters,
                List.of("hostel", "lodging")
        );

        Map<String, PlaceResult> deduplicated = new LinkedHashMap<>();
        addGooglePlaces(nearbyResponse, deduplicated);

        if (type == AccommodationType.PG || type == AccommodationType.BOTH) {
            SearchPlacesResponse pgBiasResponse = googlePlacesClient.searchText(
                    "paying guest PG accommodation",
                    latitude,
                    longitude,
                    radiusMeters,
                    null
            );
            addGooglePlaces(pgBiasResponse, deduplicated);
        }

        Map<String, VerifiedAccommodationProfile> verifiedMap = loadVerifiedProfiles(deduplicated.keySet());

        AccommodationSearchRequest filterCriteria = new AccommodationSearchRequest();
        filterCriteria.setCity("Nearby");
        filterCriteria.setType(type != null ? type : AccommodationType.BOTH);
        filterCriteria.setMinRating(minRating);
        filterCriteria.setMinReviews(minReviews);
        filterCriteria.setMaxDistanceKm(radiusKm);
        filterCriteria.setSortBy(SortOption.NEAREST);

        List<AccommodationSummaryDto> results = deduplicated.values().stream()
                .filter(place -> !"CLOSED_PERMANENTLY".equalsIgnoreCase(place.businessStatus()))
                .map(place -> toGoogleSummaryDto(place, referencePoint, verifiedMap.get(place.id())))
                .filter(summary -> matchesAllFilters(summary, filterCriteria, true))
                .sorted(buildComparator(SortOption.NEAREST, true))
                .toList();

        return new AccommodationSearchResponse(
                "Nearby",
                null,
                referencePoint,
                deduplicated.size(),
                results.size(),
                List.of("places:searchNearby(hostel,lodging)"),
                results,
                "GOOGLE",
                true
        );
    }

    List<String> buildDiscoveryQueries(
            String city,
            String location,
            AccommodationType type,
            GenderPreference gender
    ) {
        String areaAnchor = location.isEmpty() ? city : location + ", " + city;
        Set<String> queries = new LinkedHashSet<>();

        boolean includePg = type == AccommodationType.PG || type == AccommodationType.BOTH;
        boolean includeHostel = type == AccommodationType.HOSTEL || type == AccommodationType.BOTH;

        if (includePg) {
            switch (gender) {
                case BOYS -> queries.add("boys PG paying guest in " + areaAnchor);
                case GIRLS -> queries.add("girls PG paying guest in " + areaAnchor);
                case CO_LIVING -> queries.add("co living unisex PG in " + areaAnchor);
                default -> {
                    queries.add("paying guest PG in " + areaAnchor);
                    queries.add("PG accommodation near " + areaAnchor);
                }
            }
        }

        if (includeHostel) {
            switch (gender) {
                case BOYS -> queries.add("men's boys hostel in " + areaAnchor);
                case GIRLS -> queries.add("women's girls hostel in " + areaAnchor);
                case CO_LIVING -> queries.add("hostel near " + areaAnchor);
                default -> {
                    queries.add("student hostel in " + areaAnchor);
                    queries.add("hostel near " + areaAnchor);
                }
            }
        }

        return new ArrayList<>(queries);
    }

    private String resolveGeoapifyCategories(AccommodationType type) {
        if (type == AccommodationType.HOSTEL) {
            return GEOAPIFY_HOSTEL_CATEGORIES;
        }
        return GEOAPIFY_PG_AND_HOSTEL_CATEGORIES;
    }

    private boolean looksLikePgOrHostelFeature(PlaceFeature feature) {
        if (feature.properties() == null) {
            return false;
        }
        List<String> categories = feature.properties().categories();
        if (categories != null && (categories.contains("accommodation.hostel")
                || categories.contains("accommodation.guest_house")
                || categories.contains("building.dormitory"))) {
            return true;
        }
        String name = feature.properties().name();
        if (name == null) {
            return false;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.contains("pg")
                || lower.contains("p.g")
                || lower.contains("paying guest")
                || lower.contains("hostel")
                || lower.contains("dormitory")
                || lower.contains("guest house")
                || lower.contains("residency")
                || lower.contains("stay");
    }

    private void addGeoapifyFeatures(List<PlaceFeature> features, Map<String, PlaceFeature> target) {
        if (features == null) {
            return;
        }
        for (PlaceFeature feature : features) {
            addGeoapifyFeature(feature, target);
        }
    }

    private void addGeoapifyFeature(PlaceFeature feature, Map<String, PlaceFeature> target) {
        if (feature != null && feature.properties() != null
                && feature.properties().placeId() != null
                && !feature.properties().placeId().isBlank()) {
            target.putIfAbsent(feature.properties().placeId(), feature);
        }
    }

    private void recordSearchSafely(AccommodationSearchRequest request) {
        try {
            searchHistoryService.recordSearch(request, null);
        } catch (Exception ex) {
            log.warn("Unable to record search history: {}", ex.getMessage());
        }
    }

    private Map<String, VerifiedAccommodationProfile> loadVerifiedProfiles(Set<String> placeIds) {
        if (placeIds == null || placeIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return verifiedProfileRepository.findByPlaceIdIn(placeIds).stream()
                .collect(Collectors.toMap(
                        VerifiedAccommodationProfile::getPlaceId,
                        Function.identity(),
                        (a, b) -> a
                ));
    }

    private void fetchGoogleQueryPages(
            String query,
            GeoLocationDto referencePoint,
            double radiusMeters,
            Map<String, PlaceResult> deduplicatedPlaces
    ) {
        String pageToken = null;
        for (int page = 0; page < MAX_PAGES_PER_QUERY; page++) {
            SearchPlacesResponse response = googlePlacesClient.searchText(
                    query,
                    referencePoint != null ? referencePoint.latitude() : null,
                    referencePoint != null ? referencePoint.longitude() : null,
                    radiusMeters,
                    pageToken
            );
            addGooglePlaces(response, deduplicatedPlaces);
            pageToken = response.nextPageToken();
            if (pageToken == null || pageToken.isBlank()) {
                break;
            }
        }
    }

    private void addGooglePlaces(SearchPlacesResponse response, Map<String, PlaceResult> target) {
        if (response == null || response.places() == null) {
            return;
        }
        for (PlaceResult place : response.places()) {
            if (place.id() != null && !place.id().isBlank()) {
                target.putIfAbsent(place.id(), place);
            }
        }
    }

    private AccommodationSummaryDto toGoogleSummaryDto(
            PlaceResult place,
            GeoLocationDto referencePoint,
            VerifiedAccommodationProfile verifiedProfile
    ) {
        Double lat = place.location() != null ? place.location().latitude() : null;
        Double lng = place.location() != null ? place.location().longitude() : null;

        Double distanceKm = null;
        if (referencePoint != null && lat != null && lng != null) {
            distanceKm = DistanceCalculator.haversineKm(
                    referencePoint.latitude(),
                    referencePoint.longitude(),
                    lat,
                    lng
            );
        }

        String name = place.displayName() != null ? place.displayName().text() : "Unnamed Accommodation";
        String phone = mapper.firstNonBlank(place.nationalPhoneNumber(), place.internationalPhoneNumber());
        String directionsUri = mapper.buildDirectionsUri(place.id(), lat, lng, name);
        List<String> types = place.types() != null ? place.types() : List.of();

        GooglePlaceDataDto googleData = new GooglePlaceDataDto(
                place.id(),
                name,
                place.formattedAddress(),
                lat,
                lng,
                place.rating(),
                place.userRatingCount(),
                phone,
                place.websiteUri(),
                place.googleMapsUri(),
                directionsUri,
                types,
                mapper.mapPhotos(place.photos()),
                place.businessStatus()
        );

        OwnerVerifiedDataDto ownerVerified = mapper.toOwnerVerifiedDto(verifiedProfile);
        String inferredCategory = ownerVerified != null && ownerVerified.category() != null
                ? ownerVerified.category()
                : mapper.inferCategory(name, types);

        return new AccommodationSummaryDto(place.id(), inferredCategory, distanceKm, googleData, ownerVerified);
    }

    private boolean matchesAllFilters(
            AccommodationSummaryDto summary,
            AccommodationSearchRequest request,
            boolean ratingsAvailable
    ) {
        GooglePlaceDataDto place = summary.googleData();
        OwnerVerifiedDataDto verified = summary.ownerVerifiedData();

        if (ratingsAvailable) {
            if (request.getMinRating() != null) {
                if (place.rating() == null || place.rating() < request.getMinRating()) {
                    return false;
                }
            }
            if (request.getMinReviews() != null) {
                if (place.userRatingCount() == null || place.userRatingCount() < request.getMinReviews()) {
                    return false;
                }
            }
        }

        if (request.getMaxDistanceKm() != null && summary.distanceKm() != null) {
            if (summary.distanceKm() > request.getMaxDistanceKm()) {
                return false;
            }
        }

        if (!matchesCategory(summary, request.getType())) {
            return false;
        }

        if (!matchesGender(place.name(), verified, request.getGender())) {
            return false;
        }

        if (!matchesBudget(verified, request.getMinPrice(), request.getMaxPrice(), request.isOnlyVerifiedPricing())) {
            return false;
        }

        return matchesRoomPreference(verified, request.getRoomPreference(), request.isOnlyVerifiedPricing());
    }

    private boolean matchesCategory(AccommodationSummaryDto summary, AccommodationType requestedType) {
        if (requestedType == null || requestedType == AccommodationType.BOTH) {
            return true;
        }
        if (summary.ownerVerifiedData() != null && summary.ownerVerifiedData().category() != null) {
            return requestedType.name().equalsIgnoreCase(summary.ownerVerifiedData().category());
        }
        String lowerName = summary.googleData().name().toLowerCase(Locale.ROOT);
        if (requestedType == AccommodationType.PG && "HOSTEL".equals(summary.inferredCategory())) {
            return lowerName.contains("pg") || lowerName.contains("paying guest");
        }
        if (requestedType == AccommodationType.HOSTEL && "PG".equals(summary.inferredCategory())) {
            return lowerName.contains("hostel") || lowerName.contains("dormitory");
        }
        return true;
    }

    private boolean matchesGender(String name, OwnerVerifiedDataDto verified, GenderPreference requested) {
        if (requested == null || requested == GenderPreference.ANY) {
            return true;
        }
        if (verified != null && verified.genderPolicy() != null) {
            return requested.name().equalsIgnoreCase(verified.genderPolicy());
        }

        String lower = name != null ? name.toLowerCase(Locale.ROOT) : "";
        boolean mentionsGirls = lower.contains("girls") || lower.contains("girl ") || lower.contains("women")
                || lower.contains("ladies") || lower.contains("female");
        boolean mentionsBoys = lower.contains("boys") || lower.contains("boy ") || lower.contains("men's")
                || lower.contains("mens") || lower.contains("gents") || lower.contains("male");

        return switch (requested) {
            case GIRLS -> !mentionsBoys;
            case BOYS -> !mentionsGirls;
            case CO_LIVING -> !mentionsBoys && !mentionsGirls;
            case ANY -> true;
        };
    }

    private boolean matchesBudget(
            OwnerVerifiedDataDto verified,
            Integer minPrice,
            Integer maxPrice,
            boolean onlyVerifiedPricing
    ) {
        boolean hasPriceFilter = minPrice != null || maxPrice != null;
        if (!hasPriceFilter) {
            return true;
        }
        if (verified == null || (verified.minMonthlyRent() == null && verified.maxMonthlyRent() == null)) {
            return !onlyVerifiedPricing;
        }

        int verifiedMin = verified.minMonthlyRent() != null ? verified.minMonthlyRent() : verified.maxMonthlyRent();
        int verifiedMax = verified.maxMonthlyRent() != null ? verified.maxMonthlyRent() : verified.minMonthlyRent();

        if (minPrice != null && verifiedMax < minPrice) {
            return false;
        }
        return maxPrice == null || verifiedMin <= maxPrice;
    }

    private boolean matchesRoomPreference(
            OwnerVerifiedDataDto verified,
            RoomPreference requestedRoom,
            boolean onlyVerifiedPricing
    ) {
        if (requestedRoom == null || requestedRoom == RoomPreference.ANY) {
            return true;
        }
        if (verified == null || verified.roomTypes() == null || verified.roomTypes().isEmpty()) {
            return !onlyVerifiedPricing;
        }
        return verified.roomTypes().stream()
                .anyMatch(option -> option.available() && option.roomType() == requestedRoom);
    }

    private Comparator<AccommodationSummaryDto> buildComparator(SortOption sortOption, boolean ratingsAvailable) {
        SortOption effective = sortOption != null ? sortOption : SortOption.HIGHEST_RATED;
        if (!ratingsAvailable && (effective == SortOption.HIGHEST_RATED || effective == SortOption.MOST_REVIEWED)) {
            return Comparator
                    .comparing((AccommodationSummaryDto a) -> a.ownerVerifiedData() != null && a.ownerVerifiedData().verified(), Comparator.reverseOrder())
                    .thenComparing(a -> a.distanceKm() != null ? a.distanceKm() : Double.MAX_VALUE);
        }

        return switch (effective) {
            case MOST_REVIEWED -> Comparator
                    .comparing((AccommodationSummaryDto a) -> safeInt(a.googleData().userRatingCount()), Comparator.reverseOrder())
                    .thenComparing(a -> safeDouble(a.googleData().rating()), Comparator.reverseOrder());
            case NEAREST -> Comparator
                    .comparing((AccommodationSummaryDto a) -> a.distanceKm() != null ? a.distanceKm() : Double.MAX_VALUE)
                    .thenComparing(a -> safeDouble(a.googleData().rating()), Comparator.reverseOrder());
            case LOWEST_PRICE -> Comparator
                    .comparing((AccommodationSummaryDto a) -> extractEffectiveRent(a, true))
                    .thenComparing(a -> safeDouble(a.googleData().rating()), Comparator.reverseOrder());
            case HIGHEST_PRICE -> Comparator
                    .comparing((AccommodationSummaryDto a) -> extractEffectiveRent(a, false), Comparator.reverseOrder())
                    .thenComparing(a -> safeDouble(a.googleData().rating()), Comparator.reverseOrder());
            default -> Comparator
                    .comparing((AccommodationSummaryDto a) -> safeDouble(a.googleData().rating()), Comparator.reverseOrder())
                    .thenComparing(a -> safeInt(a.googleData().userRatingCount()), Comparator.reverseOrder());
        };
    }

    private int extractEffectiveRent(AccommodationSummaryDto summary, boolean ascending) {
        OwnerVerifiedDataDto verified = summary.ownerVerifiedData();
        if (verified == null || verified.minMonthlyRent() == null) {
            return ascending ? Integer.MAX_VALUE : Integer.MIN_VALUE;
        }
        return ascending ? verified.minMonthlyRent() : Objects.requireNonNullElse(verified.maxMonthlyRent(), verified.minMonthlyRent());
    }

    private double safeDouble(Double value) {
        return Objects.requireNonNullElse(value, 0.0);
    }

    private int safeInt(Integer value) {
        return Objects.requireNonNullElse(value, 0);
    }
}
