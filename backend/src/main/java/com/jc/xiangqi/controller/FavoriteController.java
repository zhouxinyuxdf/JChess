package com.jc.xiangqi.controller;

import com.jc.xiangqi.dto.ApiResponse;
import com.jc.xiangqi.dto.GameDto;
import com.jc.xiangqi.dto.PageResponse;
import com.jc.xiangqi.security.JwtUserDetails;
import com.jc.xiangqi.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<GameDto>>> listFavorites(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        try {
            PageResponse<GameDto> response = favoriteService.getFavoriteGames(
                    userDetails.getUserId(), page, limit);
            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping("/{gameId}")
    public ResponseEntity<ApiResponse<Void>> addFavorite(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @PathVariable Long gameId) {
        try {
            favoriteService.addFavorite(userDetails.getUserId(), gameId);
            return ResponseEntity.ok(ApiResponse.success("Added to favorites", null));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{gameId}")
    public ResponseEntity<ApiResponse<Void>> removeFavorite(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @PathVariable Long gameId) {
        try {
            favoriteService.removeFavorite(userDetails.getUserId(), gameId);
            return ResponseEntity.ok(ApiResponse.success("Removed from favorites", null));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
