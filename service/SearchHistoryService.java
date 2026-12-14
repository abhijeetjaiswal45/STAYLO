package com.staylo.service;

import com.staylo.dto.AccommodationSearchRequest;
import com.staylo.dto.SearchHistoryDto;
import com.staylo.entity.SearchHistory;
import com.staylo.exception.ResourceNotFoundException;
import com.staylo.repository.SearchHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Manages persistence and retrieval of recent searches and filter preferences.
 */
@Service
public class SearchHistoryService {

    private final SearchHistoryRepository searchHistoryRepository;

    public SearchHistoryService(SearchHistoryRepository searchHistoryRepository) {
        this.searchHistoryRepository = searchHistoryRepository;
    }

    @Transactional
    public void recordSearch(AccommodationSearchRequest request, Long userId) {
        if ((userId == null) && (request.getSessionKey() == null || request.getSessionKey().isBlank())) {
            return;
        }

        SearchHistory entry = new SearchHistory();
        entry.setUserId(userId);
        entry.setSessionKey(request.getSessionKey() != null ? request.getSessionKey().trim() : null);
        entry.setCity(request.getCity().trim());
        entry.setLandmarkQuery(request.getLocation() != null && !request.getLocation().isBlank()
                ? request.getLocation().trim()
                : null);
        entry.setAccommodationType(request.getType());
        entry.setMinRating(request.getMinRating() != null ? BigDecimal.valueOf(request.getMinRating()) : null);
        entry.setMinReviews(request.getMinReviews());
        entry.setMaxDistanceKm(request.getMaxDistanceKm() != null ? BigDecimal.valueOf(request.getMaxDistanceKm()) : null);
        entry.setMinRent(request.getMinPrice());
        entry.setMaxRent(request.getMaxPrice());
        entry.setGenderPreference(request.getGender());
        entry.setRoomPreference(request.getRoomPreference());

        searchHistoryRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<SearchHistoryDto> getRecentSearches(String sessionKey, Long userId) {
        List<SearchHistory> entries;
        if (userId != null) {
            entries = searchHistoryRepository.findTop10ByUserIdOrderBySearchedAtDesc(userId);
        } else if (sessionKey != null && !sessionKey.isBlank()) {
            entries = searchHistoryRepository.findTop10BySessionKeyOrderBySearchedAtDesc(sessionKey.trim());
        } else {
            return List.of();
        }

        return entries.stream().map(this::toDto).toList();
    }

    @Transactional
    public void deleteSearchEntry(Long id, String sessionKey) {
        SearchHistory entry = searchHistoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Search history entry not found"));

        if (entry.getSessionKey() != null && sessionKey != null
                && !entry.getSessionKey().equals(sessionKey.trim())) {
            throw new IllegalArgumentException("You do not have permission to delete this search entry");
        }
        searchHistoryRepository.delete(entry);
    }

    private SearchHistoryDto toDto(SearchHistory entity) {
        return new SearchHistoryDto(
                entity.getId(),
                entity.getCity(),
                entity.getLandmarkQuery(),
                entity.getAccommodationType(),
                entity.getMinRating() != null ? entity.getMinRating().doubleValue() : null,
                entity.getMinReviews(),
                entity.getMaxDistanceKm() != null ? entity.getMaxDistanceKm().doubleValue() : null,
                entity.getMinRent(),
                entity.getMaxRent(),
                entity.getGenderPreference(),
                entity.getRoomPreference(),
                entity.getSearchedAt()
        );
    }
}
