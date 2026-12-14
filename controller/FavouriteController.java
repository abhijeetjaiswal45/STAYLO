package com.staylo.controller;

import com.staylo.config.StayloUserPrincipal;
import com.staylo.dto.AddFavouriteRequest;
import com.staylo.dto.ApiResponse;
import com.staylo.dto.FavouriteDto;
import com.staylo.service.FavouriteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Authenticated endpoints for saving, listing, and removing favourite accommodations.
 */
@RestController
@RequestMapping("/api/favourites")
public class FavouriteController {

    private final FavouriteService favouriteService;

    public FavouriteController(FavouriteService favouriteService) {
        this.favouriteService = favouriteService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FavouriteDto>> addFavourite(
            @AuthenticationPrincipal StayloUserPrincipal principal,
            @Valid @RequestBody AddFavouriteRequest request
    ) {
        FavouriteDto created = favouriteService.addFavourite(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Saved to favourites", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<FavouriteDto>>> getFavourites(
            @AuthenticationPrincipal StayloUserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(favouriteService.getUserFavourites(principal.userId())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> removeFavourite(
            @AuthenticationPrincipal StayloUserPrincipal principal,
            @PathVariable Long id
    ) {
        favouriteService.removeFavourite(principal.userId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Removed from favourites", null));
    }
}
