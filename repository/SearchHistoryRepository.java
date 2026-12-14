package com.staylo.repository;

import com.staylo.entity.SearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Persistence access for recent search queries and filter preferences.
 */
public interface SearchHistoryRepository extends JpaRepository<SearchHistory, Long> {

    List<SearchHistory> findTop10BySessionKeyOrderBySearchedAtDesc(String sessionKey);

    List<SearchHistory> findTop10ByUserIdOrderBySearchedAtDesc(Long userId);
}
