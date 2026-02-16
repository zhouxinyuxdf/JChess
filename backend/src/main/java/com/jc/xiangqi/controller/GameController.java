package com.jc.xiangqi.controller;

import com.jc.xiangqi.dto.*;
import com.jc.xiangqi.security.JwtUserDetails;
import com.jc.xiangqi.service.GameService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/games")
@RequiredArgsConstructor
public class GameController {

    private final GameService gameService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<GameDto>>> listGames(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        try {
            PageResponse<GameDto> response = gameService.getGamesByUserId(userDetails.getUserId(), page, limit);
            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<PageResponse<GameDto>>> listPublicGames(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        try {
            PageResponse<GameDto> response = gameService.getPublicGames(page, limit);
            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<PageResponse<GameDto>>> searchGames(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long tagId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        try {
            PageResponse<GameDto> response = gameService.searchGames(
                    userDetails.getUserId(), keyword, tagId, page, limit);
            return ResponseEntity.ok(ApiResponse.success(response));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<GameDto>> getGame(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @PathVariable Long id) {
        try {
            GameDto game = gameService.getGameById(id, userDetails.getUserId());
            return ResponseEntity.ok(ApiResponse.success(game));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<ApiResponse<GameDto>> createGame(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @Valid @RequestBody GameRequest request) {
        try {
            GameDto game = gameService.createGame(userDetails.getUserId(), userDetails.getRole(), request);
            return ResponseEntity.ok(ApiResponse.success("Game created successfully", game));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<GameDto>> updateGame(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody GameRequest request) {
        try {
            GameDto game = gameService.updateGame(id, userDetails.getUserId(), userDetails.getRole(), request);
            return ResponseEntity.ok(ApiResponse.success("Game updated successfully", game));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteGame(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @PathVariable Long id) {
        try {
            gameService.deleteGame(id, userDetails.getUserId(), userDetails.getRole());
            return ResponseEntity.ok(ApiResponse.success("Game deleted successfully", null));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Validate game data without saving.
     * Useful for client-side pre-validation checks.
     */
    @PostMapping("/validate")
    public ResponseEntity<ApiResponse<ValidationResult>> validateGame(
            @RequestBody String gameData) {
        try {
            ValidationResult result = gameService.validateGameData(gameData);
            return ResponseEntity.ok(ApiResponse.success(result));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
