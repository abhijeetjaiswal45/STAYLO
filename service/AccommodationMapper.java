package com.staylo.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.staylo.client.GeoapifyApiModels.PlaceFeature;
import com.staylo.client.GeoapifyApiModels.PlaceProperties;
import com.staylo.client.GooglePlacesApiModels.PlacePhoto;
import com.staylo.dto.AccommodationSummaryDto;
import com.staylo.dto.GeoLocationDto;
import com.staylo.dto.GooglePlaceDataDto;
import com.staylo.dto.GooglePlaceDetailDto;
import com.staylo.dto.OwnerVerifiedDataDto;
import com.staylo.dto.PhotoDto;
import com.staylo.dto.RoomShareOptionDto;
import com.staylo.entity.VerifiedAccommodationProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Shared mapping helpers used across accommodation discovery, detail, and favourites services.
 */
@Component
public class AccommodationMapper {

    private static final Logger log = LoggerFactory.getLogger(AccommodationMapper.class);
    private static final int MAX_PHOTOS_PER_PLACE = 5;

    private final ObjectMapper objectMapper;

    public AccommodationMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public AccommodationSummaryDto toGeoapifySummaryDto(
            PlaceFeature feature,
            GeoLocationDto referencePoint,
            VerifiedAccommodationProfile verifiedProfile
    ) {
        PlaceProperties props = feature.properties();
        Double lat = extractGeoapifyLat(feature);
        Double lng = extractGeoapifyLng(feature);

        Double distanceKm = null;
        if (referencePoint != null && lat != null && lng != null) {
            distanceKm = DistanceCalculator.haversineKm(
                    referencePoint.latitude(),
                    referencePoint.longitude(),
                    lat,
                    lng
            );
        } else if (props != null && props.distance() != null) {
            distanceKm = Math.round((props.distance() / 1000.0) * 100.0) / 100.0;
        }

        String placeId = props != null ? props.placeId() : null;
        String name = firstNonBlank(
                props != null ? props.name() : null,
                props != null ? props.addressLine1() : null
        );
        if (name == null) {
            name = "Unnamed Accommodation";
        }
        String address = firstNonBlank(
                props != null ? props.formatted() : null,
                props != null ? props.addressLine2() : null
        );
        String phone = extractGeoapifyPhone(props);
        String website = extractGeoapifyWebsite(props);
        String osmMapUri = buildOsmMapUri(lat, lng);
        String directionsUri = buildDirectionsUri(null, lat, lng, name);
        List<String> categories = props != null && props.categories() != null ? props.categories() : List.of();

        GooglePlaceDataDto placeData = new GooglePlaceDataDto(
                placeId,
                name,
                address,
                lat,
                lng,
                null, // Geoapify/OSM does not provide user star ratings
                null, // Geoapify/OSM does not provide review counts
                phone,
                website,
                osmMapUri,
                directionsUri,
                categories,
                List.of(),
                "OPERATIONAL"
        );

        OwnerVerifiedDataDto ownerVerified = toOwnerVerifiedDto(verifiedProfile);
        String inferredCategory = ownerVerified != null && ownerVerified.category() != null
                ? ownerVerified.category()
                : inferCategory(name, categories);

        return new AccommodationSummaryDto(placeId, inferredCategory, distanceKm, placeData, ownerVerified);
    }

    public GooglePlaceDetailDto toGeoapifyDetailDto(PlaceFeature feature) {
        PlaceProperties props = feature.properties();
        Double lat = extractGeoapifyLat(feature);
        Double lng = extractGeoapifyLng(feature);

        String placeId = props != null ? props.placeId() : null;
        String name = firstNonBlank(
                props != null ? props.name() : null,
                props != null ? props.addressLine1() : null
        );
        if (name == null) {
            name = "Unnamed Accommodation";
        }
        String address = firstNonBlank(
                props != null ? props.formatted() : null,
                props != null ? props.addressLine2() : null
        );
        String phone = extractGeoapifyPhone(props);
        String website = extractGeoapifyWebsite(props);
        String osmMapUri = buildOsmMapUri(lat, lng);
        String directionsUri = buildDirectionsUri(null, lat, lng, name);
        List<String> categories = props != null && props.categories() != null ? props.categories() : List.of();

        List<String> openingHours = (props != null && props.openingHours() != null && !props.openingHours().isBlank())
                ? Arrays.stream(props.openingHours().split(";"))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList()
                : List.of();

        return new GooglePlaceDetailDto(
                placeId,
                name,
                address,
                lat,
                lng,
                null,
                null,
                phone,
                website,
                osmMapUri,
                directionsUri,
                categories,
                List.of(),
                openingHours,
                List.of(),
                "OPERATIONAL"
        );
    }

    public Double extractGeoapifyLat(PlaceFeature feature) {
        if (feature.properties() != null && feature.properties().lat() != null) {
            return feature.properties().lat();
        }
        if (feature.geometry() != null && feature.geometry().coordinates() != null
                && feature.geometry().coordinates().size() >= 2) {
            return feature.geometry().coordinates().get(1);
        }
        return null;
    }

    public Double extractGeoapifyLng(PlaceFeature feature) {
        if (feature.properties() != null && feature.properties().lon() != null) {
            return feature.properties().lon();
        }
        if (feature.geometry() != null && feature.geometry().coordinates() != null
                && feature.geometry().coordinates().size() >= 2) {
            return feature.geometry().coordinates().get(0);
        }
        return null;
    }

    public String buildOsmMapUri(Double lat, Double lng) {
        if (lat == null || lng == null) {
            return null;
        }
        return "https://www.openstreetmap.org/?mlat=" + lat + "&mlon=" + lng + "#map=17/" + lat + "/" + lng;
    }

    public OwnerVerifiedDataDto toOwnerVerifiedDto(VerifiedAccommodationProfile profile) {
        if (profile == null) {
            return null;
        }
        List<RoomShareOptionDto> roomTypes = parseJsonList(
                profile.getRoomTypesJson(), new TypeReference<>() {});
        List<String> facilities = parseJsonList(
                profile.getFacilitiesJson(), new TypeReference<>() {});

        return new OwnerVerifiedDataDto(
                true,
                profile.getVerifiedPhone(),
                profile.getAlternatePhone(),
                profile.getAccommodationCategory() != null ? profile.getAccommodationCategory().name() : null,
                profile.getGenderPolicy() != null ? profile.getGenderPolicy().name() : null,
                profile.getMinMonthlyRent(),
                profile.getMaxMonthlyRent(),
                roomTypes,
                facilities
        );
    }

    public List<PhotoDto> mapPhotos(List<PlacePhoto> rawPhotos) {
        if (rawPhotos == null || rawPhotos.isEmpty()) {
            return List.of();
        }
        return rawPhotos.stream()
                .filter(p -> p.name() != null && !p.name().isBlank())
                .limit(MAX_PHOTOS_PER_PLACE)
                .map(p -> {
                    String encodedName = URLEncoder.encode(p.name(), StandardCharsets.UTF_8);
                    String proxyUrl = "/api/accommodations/photos?name=" + encodedName + "&maxWidth=800";
                    String attribution = (p.authorAttributions() != null && !p.authorAttributions().isEmpty())
                            ? p.authorAttributions().get(0).displayName()
                            : null;
                    return new PhotoDto(p.name(), p.widthPx(), p.heightPx(), proxyUrl, attribution);
                })
                .toList();
    }

    public String inferCategory(String name, List<String> types) {
        String lower = name != null ? name.toLowerCase(Locale.ROOT) : "";
        boolean mentionsPg = lower.contains("pg") || lower.contains("p.g") || lower.contains("paying guest");
        boolean mentionsHostel = lower.contains("hostel")
                || lower.contains("dormitory")
                || (types != null && (types.contains("hostel")
                        || types.contains("accommodation.hostel")
                        || types.contains("building.dormitory")));
        boolean isGuestHouse = types != null && types.contains("accommodation.guest_house");

        if (mentionsPg && mentionsHostel) {
            return "PG / HOSTEL";
        }
        if (mentionsPg || isGuestHouse) {
            return "PG";
        }
        if (mentionsHostel) {
            return "HOSTEL";
        }
        return "PG / HOSTEL";
    }

    public String buildDirectionsUri(String placeId, Double lat, Double lng, String name) {
        if (lat != null && lng != null) {
            String base = "https://www.google.com/maps/dir/?api=1&destination=" + lat + "," + lng;
            return placeId != null ? base + "&destination_place_id=" + URLEncoder.encode(placeId, StandardCharsets.UTF_8) : base;
        }
        if (name != null) {
            return "https://www.google.com/maps/search/?api=1&query=" + URLEncoder.encode(name, StandardCharsets.UTF_8);
        }
        return null;
    }

    public String firstNonBlank(String primary, String secondary) {
        if (primary != null && !primary.isBlank()) {
            return primary;
        }
        return (secondary != null && !secondary.isBlank()) ? secondary : null;
    }

    private String extractGeoapifyPhone(PlaceProperties props) {
        if (props == null) {
            return null;
        }
        if (props.contact() != null) {
            if (props.contact().phone() != null && !props.contact().phone().isBlank()) {
                return props.contact().phone().trim();
            }
            if (props.contact().phoneOther() != null && !props.contact().phoneOther().isEmpty()) {
                return props.contact().phoneOther().get(0);
            }
        }
        Map<String, Object> raw = props.datasource() != null ? props.datasource().raw() : null;
        if (raw != null) {
            for (String key : List.of("phone", "contact:phone", "mobile", "contact:mobile")) {
                Object val = raw.get(key);
                if (val != null && !String.valueOf(val).isBlank()) {
                    return String.valueOf(val).trim();
                }
            }
        }
        return null;
    }

    private String extractGeoapifyWebsite(PlaceProperties props) {
        if (props == null) {
            return null;
        }
        if (props.website() != null && !props.website().isBlank()) {
            return props.website().trim();
        }
        Map<String, Object> raw = props.datasource() != null ? props.datasource().raw() : null;
        if (raw != null) {
            for (String key : List.of("website", "contact:website", "url")) {
                Object val = raw.get(key);
                if (val != null && !String.valueOf(val).isBlank()) {
                    return String.valueOf(val).trim();
                }
            }
        }
        return null;
    }

    private <T> List<T> parseJsonList(String json, TypeReference<List<T>> typeRef) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (Exception ex) {
            log.warn("Failed to parse verified JSON field: {}", ex.getMessage());
            return List.of();
        }
    }
}
