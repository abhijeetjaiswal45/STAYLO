package com.staylo.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Query criteria for accommodation discovery via GET /api/accommodations/search.
 */
public class AccommodationSearchRequest {

    @NotBlank(message = "City is required for accommodation search")
    private String city;

    private AccommodationType type = AccommodationType.BOTH;

    private String location;

    @DecimalMin(value = "0.0", message = "Minimum rating cannot be negative")
    @DecimalMax(value = "5.0", message = "Minimum rating cannot exceed 5.0")
    private Double minRating;

    @Min(value = 0, message = "Minimum review count cannot be negative")
    private Integer minReviews;

    @DecimalMin(value = "0.5", message = "Maximum distance must be at least 0.5 km")
    @DecimalMax(value = "50.0", message = "Maximum distance cannot exceed 50 km")
    private Double maxDistanceKm = 10.0;

    @Min(value = 0, message = "Minimum monthly price cannot be negative")
    private Integer minPrice;

    @Min(value = 0, message = "Maximum monthly price cannot be negative")
    private Integer maxPrice;

    private GenderPreference gender = GenderPreference.ANY;

    private RoomPreference roomPreference = RoomPreference.ANY;

    private SortOption sortBy = SortOption.HIGHEST_RATED;

    private boolean onlyVerifiedPricing = false;

    private String sessionKey;

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public AccommodationType getType() {
        return type;
    }

    public void setType(AccommodationType type) {
        this.type = type != null ? type : AccommodationType.BOTH;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Double getMinRating() {
        return minRating;
    }

    public void setMinRating(Double minRating) {
        this.minRating = minRating;
    }

    public Integer getMinReviews() {
        return minReviews;
    }

    public void setMinReviews(Integer minReviews) {
        this.minReviews = minReviews;
    }

    public Double getMaxDistanceKm() {
        return maxDistanceKm;
    }

    public void setMaxDistanceKm(Double maxDistanceKm) {
        this.maxDistanceKm = maxDistanceKm;
    }

    public Integer getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(Integer minPrice) {
        this.minPrice = minPrice;
    }

    public Integer getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(Integer maxPrice) {
        this.maxPrice = maxPrice;
    }

    public GenderPreference getGender() {
        return gender;
    }

    public void setGender(GenderPreference gender) {
        this.gender = gender != null ? gender : GenderPreference.ANY;
    }

    public RoomPreference getRoomPreference() {
        return roomPreference;
    }

    public void setRoomPreference(RoomPreference roomPreference) {
        this.roomPreference = roomPreference != null ? roomPreference : RoomPreference.ANY;
    }

    public SortOption getSortBy() {
        return sortBy;
    }

    public void setSortBy(SortOption sortBy) {
        this.sortBy = sortBy != null ? sortBy : SortOption.HIGHEST_RATED;
    }

    public boolean isOnlyVerifiedPricing() {
        return onlyVerifiedPricing;
    }

    public void setOnlyVerifiedPricing(boolean onlyVerifiedPricing) {
        this.onlyVerifiedPricing = onlyVerifiedPricing;
    }

    public String getSessionKey() {
        return sessionKey;
    }

    public void setSessionKey(String sessionKey) {
        this.sessionKey = sessionKey;
    }
}
