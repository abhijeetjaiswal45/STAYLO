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
 * Owner-submitted listing claim and official accommodation details awaiting admin verification.
 */
@Entity
@Table(name = "accommodation_claims")
public class AccommodationClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "place_id", nullable = false, length = 255)
    private String placeId;

    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;

    @Column(name = "submitted_business_name", nullable = false, length = 255)
    private String submittedBusinessName;

    @Column(name = "official_phone", nullable = false, length = 25)
    private String officialPhone;

    @Column(name = "alternate_phone", length = 25)
    private String alternatePhone;

    @Column(name = "official_email", length = 190)
    private String officialEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "proposed_category", nullable = false, length = 20)
    private AccommodationType proposedCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "proposed_gender_policy", nullable = false, length = 20)
    private GenderPreference proposedGenderPolicy;

    @Column(name = "proposed_min_rent")
    private Integer proposedMinRent;

    @Column(name = "proposed_max_rent")
    private Integer proposedMaxRent;

    @Column(name = "proposed_room_types_json", columnDefinition = "TEXT")
    private String proposedRoomTypesJson;

    @Column(name = "proposed_facilities_json", columnDefinition = "TEXT")
    private String proposedFacilitiesJson;

    @Column(name = "verification_notes", columnDefinition = "TEXT")
    private String verificationNotes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClaimStatus status = ClaimStatus.PENDING;

    @Column(name = "reviewed_by_admin_id")
    private Long reviewedByAdminId;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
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

    public Long getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(Long ownerUserId) {
        this.ownerUserId = ownerUserId;
    }

    public String getSubmittedBusinessName() {
        return submittedBusinessName;
    }

    public void setSubmittedBusinessName(String submittedBusinessName) {
        this.submittedBusinessName = submittedBusinessName;
    }

    public String getOfficialPhone() {
        return officialPhone;
    }

    public void setOfficialPhone(String officialPhone) {
        this.officialPhone = officialPhone;
    }

    public String getAlternatePhone() {
        return alternatePhone;
    }

    public void setAlternatePhone(String alternatePhone) {
        this.alternatePhone = alternatePhone;
    }

    public String getOfficialEmail() {
        return officialEmail;
    }

    public void setOfficialEmail(String officialEmail) {
        this.officialEmail = officialEmail;
    }

    public AccommodationType getProposedCategory() {
        return proposedCategory;
    }

    public void setProposedCategory(AccommodationType proposedCategory) {
        this.proposedCategory = proposedCategory;
    }

    public GenderPreference getProposedGenderPolicy() {
        return proposedGenderPolicy;
    }

    public void setProposedGenderPolicy(GenderPreference proposedGenderPolicy) {
        this.proposedGenderPolicy = proposedGenderPolicy;
    }

    public Integer getProposedMinRent() {
        return proposedMinRent;
    }

    public void setProposedMinRent(Integer proposedMinRent) {
        this.proposedMinRent = proposedMinRent;
    }

    public Integer getProposedMaxRent() {
        return proposedMaxRent;
    }

    public void setProposedMaxRent(Integer proposedMaxRent) {
        this.proposedMaxRent = proposedMaxRent;
    }

    public String getProposedRoomTypesJson() {
        return proposedRoomTypesJson;
    }

    public void setProposedRoomTypesJson(String proposedRoomTypesJson) {
        this.proposedRoomTypesJson = proposedRoomTypesJson;
    }

    public String getProposedFacilitiesJson() {
        return proposedFacilitiesJson;
    }

    public void setProposedFacilitiesJson(String proposedFacilitiesJson) {
        this.proposedFacilitiesJson = proposedFacilitiesJson;
    }

    public String getVerificationNotes() {
        return verificationNotes;
    }

    public void setVerificationNotes(String verificationNotes) {
        this.verificationNotes = verificationNotes;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    public void setStatus(ClaimStatus status) {
        this.status = status;
    }

    public Long getReviewedByAdminId() {
        return reviewedByAdminId;
    }

    public void setReviewedByAdminId(Long reviewedByAdminId) {
        this.reviewedByAdminId = reviewedByAdminId;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Instant reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
