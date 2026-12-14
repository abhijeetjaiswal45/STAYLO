package com.staylo.entity;

import com.staylo.dto.AccommodationType;
import com.staylo.dto.GenderPreference;
import com.staylo.dto.RoomPreference;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Persists user or browser-session search criteria for recent searches and preferences.
 */
@Entity
@Table(name = "search_history")
public class SearchHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "session_key", length = 100)
    private String sessionKey;

    @Column(nullable = false, length = 120)
    private String city;

    @Column(name = "landmark_query", length = 255)
    private String landmarkQuery;

    @Enumerated(EnumType.STRING)
    @Column(name = "accommodation_type", nullable = false, length = 20)
    private AccommodationType accommodationType = AccommodationType.BOTH;

    @Column(name = "min_rating", precision = 2, scale = 1)
    private BigDecimal minRating;

    @Column(name = "min_reviews")
    private Integer minReviews;

    @Column(name = "max_distance_km", precision = 5, scale = 2)
    private BigDecimal maxDistanceKm;

    @Column(name = "min_rent")
    private Integer minRent;

    @Column(name = "max_rent")
    private Integer maxRent;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender_preference", nullable = false, length = 20)
    private GenderPreference genderPreference = GenderPreference.ANY;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_preference", nullable = false, length = 20)
    private RoomPreference roomPreference = RoomPreference.ANY;

    @Column(name = "searched_at", nullable = false)
    private Instant searchedAt;

    @PrePersist
    void onCreate() {
        if (this.searchedAt == null) {
            this.searchedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getSessionKey() {
        return sessionKey;
    }

    public void setSessionKey(String sessionKey) {
        this.sessionKey = sessionKey;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getLandmarkQuery() {
        return landmarkQuery;
    }

    public void setLandmarkQuery(String landmarkQuery) {
        this.landmarkQuery = landmarkQuery;
    }

    public AccommodationType getAccommodationType() {
        return accommodationType;
    }

    public void setAccommodationType(AccommodationType accommodationType) {
        this.accommodationType = accommodationType;
    }

    public BigDecimal getMinRating() {
        return minRating;
    }

    public void setMinRating(BigDecimal minRating) {
        this.minRating = minRating;
    }

    public Integer getMinReviews() {
        return minReviews;
    }

    public void setMinReviews(Integer minReviews) {
        this.minReviews = minReviews;
    }

    public BigDecimal getMaxDistanceKm() {
        return maxDistanceKm;
    }

    public void setMaxDistanceKm(BigDecimal maxDistanceKm) {
        this.maxDistanceKm = maxDistanceKm;
    }

    public Integer getMinRent() {
        return minRent;
    }

    public void setMinRent(Integer minRent) {
        this.minRent = minRent;
    }

    public Integer getMaxRent() {
        return maxRent;
    }

    public void setMaxRent(Integer maxRent) {
        this.maxRent = maxRent;
    }

    public GenderPreference getGenderPreference() {
        return genderPreference;
    }

    public void setGenderPreference(GenderPreference genderPreference) {
        this.genderPreference = genderPreference;
    }

    public RoomPreference getRoomPreference() {
        return roomPreference;
    }

    public void setRoomPreference(RoomPreference roomPreference) {
        this.roomPreference = roomPreference;
    }

    public Instant getSearchedAt() {
        return searchedAt;
    }

    public void setSearchedAt(Instant searchedAt) {
        this.searchedAt = searchedAt;
    }
}
