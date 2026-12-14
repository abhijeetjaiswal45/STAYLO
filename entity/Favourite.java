package com.staylo.entity;

import com.staylo.dto.AccommodationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * User-bookmarked accommodation referencing a Google Place ID.
 */
@Entity
@Table(
        name = "favourites",
        uniqueConstraints = @UniqueConstraint(name = "uk_favourites_user_place", columnNames = {"user_id", "place_id"})
)
public class Favourite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "place_id", nullable = false, length = 255)
    private String placeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "accommodation_type_hint", length = 20)
    private AccommodationType accommodationTypeHint;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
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

    public String getPlaceId() {
        return placeId;
    }

    public void setPlaceId(String placeId) {
        this.placeId = placeId;
    }

    public AccommodationType getAccommodationTypeHint() {
        return accommodationTypeHint;
    }

    public void setAccommodationTypeHint(AccommodationType accommodationTypeHint) {
        this.accommodationTypeHint = accommodationTypeHint;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
