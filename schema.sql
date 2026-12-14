-- Staylo MySQL 8.0 Schema
-- Note: In compliance with Google Maps Platform Terms of Service, Staylo does NOT
-- permanently mirror Google Places business content (ratings, reviews, addresses, photos).
-- Only Google Place IDs (`place_id`) and Staylo-owned / owner-submitted data are persisted.

CREATE DATABASE IF NOT EXISTS staylo
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE staylo;

-- 1. Users (Students, Professionals, Accommodation Owners, Admins)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(190) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(25) NULL,
    role ENUM('USER', 'OWNER', 'ADMIN') NOT NULL DEFAULT 'USER',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_email (email)
) ENGINE=InnoDB;

-- 2. Saved Favourite Accommodations (references Google Place ID)
CREATE TABLE IF NOT EXISTS favourites (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    place_id VARCHAR(255) NOT NULL,
    accommodation_type_hint ENUM('PG', 'HOSTEL') NULL,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_favourites_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uk_favourites_user_place (user_id, place_id),
    INDEX idx_favourites_place_id (place_id)
) ENGINE=InnoDB;

-- 3. User Search Preferences & History
CREATE TABLE IF NOT EXISTS search_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    session_key VARCHAR(100) NULL,
    city VARCHAR(120) NOT NULL,
    landmark_query VARCHAR(255) NULL,
    accommodation_type ENUM('PG', 'HOSTEL', 'BOTH') NOT NULL DEFAULT 'BOTH',
    min_rating DECIMAL(2, 1) NULL,
    min_reviews INT NULL,
    max_distance_km DECIMAL(5, 2) NULL,
    min_rent INT NULL,
    max_rent INT NULL,
    gender_preference ENUM('BOYS', 'GIRLS', 'CO_LIVING', 'ANY') NOT NULL DEFAULT 'ANY',
    room_preference ENUM('SINGLE', 'DOUBLE', 'TRIPLE', 'FOUR_PLUS', 'ANY') NOT NULL DEFAULT 'ANY',
    searched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_search_history_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_search_history_user (user_id, searched_at DESC),
    INDEX idx_search_history_session (session_key, searched_at DESC)
) ENGINE=InnoDB;

-- 4. Owner Listing Claims & Verification Workflow
CREATE TABLE IF NOT EXISTS accommodation_claims (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    place_id VARCHAR(255) NOT NULL,
    owner_user_id BIGINT NOT NULL,
    submitted_business_name VARCHAR(255) NOT NULL,
    official_phone VARCHAR(25) NOT NULL,
    alternate_phone VARCHAR(25) NULL,
    official_email VARCHAR(190) NULL,
    proposed_category ENUM('PG', 'HOSTEL') NOT NULL,
    proposed_gender_policy ENUM('BOYS', 'GIRLS', 'CO_LIVING') NOT NULL,
    proposed_min_rent INT NULL,
    proposed_max_rent INT NULL,
    proposed_room_types_json JSON NULL,
    proposed_facilities_json JSON NULL,
    verification_notes TEXT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    reviewed_by_admin_id BIGINT NULL,
    reviewed_at TIMESTAMP NULL,
    rejection_reason VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_claims_owner FOREIGN KEY (owner_user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_claims_admin FOREIGN KEY (reviewed_by_admin_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_claims_place_status (place_id, status),
    INDEX idx_claims_status (status, created_at DESC)
) ENGINE=InnoDB;

-- 5. Admin-Verified Owner Details (Separated from Google Places data)
CREATE TABLE IF NOT EXISTS verified_accommodation_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    place_id VARCHAR(255) NOT NULL UNIQUE,
    claim_id BIGINT NOT NULL,
    verified_phone VARCHAR(25) NOT NULL,
    alternate_phone VARCHAR(25) NULL,
    accommodation_category ENUM('PG', 'HOSTEL') NOT NULL,
    gender_policy ENUM('BOYS', 'GIRLS', 'CO_LIVING') NOT NULL,
    min_monthly_rent INT NULL,
    max_monthly_rent INT NULL,
    room_types_json JSON NULL,
    facilities_json JSON NULL,
    verified_by_admin_id BIGINT NULL,
    verified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_verified_claim FOREIGN KEY (claim_id) REFERENCES accommodation_claims(id) ON DELETE CASCADE,
    CONSTRAINT fk_verified_admin FOREIGN KEY (verified_by_admin_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_verified_filters (accommodation_category, gender_policy, min_monthly_rent, max_monthly_rent)
) ENGINE=InnoDB;
