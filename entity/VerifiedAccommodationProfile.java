package com.staylo.entity;

import com.staylo.dto.AccommodationType;
import com.staylo.dto.GenderPreference;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Admin-verified accommodation metadata submitted by property owners,
 * keyed by Google Place ID without duplicating Google-owned fields.
 */
@Entity
@Table(name = "verified_accommodation_profiles")
public class VerifiedAccommodationProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "place_id", nullable = false, unique = true, length = 255)
    private String placeId;

    @Column(name = "claim_id", nullable = false)
    private Long claimId;

    @Column(name = "verified_phone", nullable = false, length = 25)
    private String verifiedPhone;

    @Column(name = "alternate_phone", length = 25)
    private String alternatePhone;

    @Enumerated(EnumType.STRING)
    @Column(name = "accommodation_category", nullable = false, length = 20)
    private AccommodationType accommodationCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender_policy", nullable = false, length = 20)
    private GenderPreference genderPolicy;

    @Column(name = "min_monthly_rent")
    private Integer minMonthlyRent;

    @Column(name = "max_monthly_rent")
    private Integer maxMonthlyRent;

    @Column(name = "room_types_json", columnDefinition = "TEXT")
    private String roomTypesJson;

    @Column(name = "facilities_json", columnDefinition = "TEXT")
    private String facilitiesJson;

    @Column(name = "verified_by_admin_id")
    private Long verifiedByAdminId;

    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.verifiedAt == null) {
            this.verifiedAt = now;
        }
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPlaceId() {
        return placeId;
    }

    public void setPlaceId(String placeId) {
        this.placeId = placeId;
    }

    public Long getClaimId() {
        return claimId;
    }

    public void setClaimId(Long claimId) {
        this.claimId = claimId;
    }

    public String getVerifiedPhone() {
        return verifiedPhone;
    }

    public void setVerifiedPhone(String verifiedPhone) {
        this.verifiedPhone = verifiedPhone;
    }

    public String getAlternatePhone() {
        return alternatePhone;
    }

    public void setAlternatePhone(String alternatePhone) {
        this.alternatePhone = alternatePhone;
    }

    public AccommodationType getAccommodationCategory() {
        return accommodationCategory;
    }

    public void setAccommodationCategory(AccommodationType accommodationCategory) {
        this.accommodationCategory = accommodationCategory;
    }

    public GenderPreference getGenderPolicy() {
        return genderPolicy;
    }

    public void setGenderPolicy(GenderPreference genderPolicy) {
        this.genderPolicy = genderPolicy;
    }

    public Integer getMinMonthlyRent() {
        return minMonthlyRent;
    }

    public void setMinMonthlyRent(Integer minMonthlyRent) {
        this.minMonthlyRent = minMonthlyRent;
    }

    public Integer getMaxMonthlyRent() {
        return maxMonthlyRent;
    }

    public void setMaxMonthlyRent(Integer maxMonthlyRent) {
        this.maxMonthlyRent = maxMonthlyRent;
    }

    public String getRoomTypesJson() {
        return roomTypesJson;
    }

    public void setRoomTypesJson(String roomTypesJson) {
        this.roomTypesJson = roomTypesJson;
    }

    public String getFacilitiesJson() {
        return facilitiesJson;
    }

    public void setFacilitiesJson(String facilitiesJson) {
        this.facilitiesJson = facilitiesJson;
    }

    public Long getVerifiedByAdminId() {
        return verifiedByAdminId;
    }

    public void setVerifiedByAdminId(Long verifiedByAdminId) {
        this.verifiedByAdminId = verifiedByAdminId;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(Instant verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
