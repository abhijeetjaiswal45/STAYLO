package com.staylo.controller;

import com.staylo.dto.ApiResponse;
import com.staylo.dto.SearchHistoryDto;
import com.staylo.service.SearchHistoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes endpoints to read and clear recent accommodation searches.
 */
@RestController
@RequestMapping("/api/search-history")
public class SearchHistoryController {

    private final SearchHistoryService searchHistoryService;

    public SearchHistoryController(SearchHistoryService searchHistoryService) {
        this.searchHistoryService = searchHistoryService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SearchHistoryDto>>> getRecentSearches(
            @RequestParam(required = false) String sessionKey
    ) {
        return ResponseEntity.ok(ApiResponse.ok(searchHistoryService.getRecentSearches(sessionKey, null)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSearchEntry(
            @PathVariable Long id,
            @RequestParam(required = false) String sessionKey
    ) {
        searchHistoryService.deleteSearchEntry(id, sessionKey);
        return ResponseEntity.ok(ApiResponse.ok("Search entry removed", null));
    }
}
