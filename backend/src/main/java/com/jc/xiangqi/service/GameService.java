package com.jc.xiangqi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jc.xiangqi.dto.GameDto;
import com.jc.xiangqi.dto.GameRequest;
import com.jc.xiangqi.dto.PageResponse;
import com.jc.xiangqi.dto.ValidationResult;
import com.jc.xiangqi.entity.Game;
import com.jc.xiangqi.entity.Tag;
import com.jc.xiangqi.mapper.GameMapper;
import com.jc.xiangqi.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GameService {

    private final GameMapper gameMapper;
    private final TagMapper tagMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PageResponse<GameDto> getGamesByUserId(Long userId, int page, int limit) {
        int offset = (page - 1) * limit;
        List<Game> games = gameMapper.findByUserId(userId, offset, limit);
        int total = gameMapper.countByUserId(userId);
        List<GameDto> gameDtos = games.stream()
                .map(game -> toGameDtoForList(game, List.of()))
                .collect(Collectors.toList());
        return PageResponse.of(gameDtos, page, limit, total);
    }

    public PageResponse<GameDto> getPublicGames(int page, int limit) {
        int offset = (page - 1) * limit;
        List<Game> games = gameMapper.findPublicGames(offset, limit);
        int total = gameMapper.countPublicGames();
        List<GameDto> gameDtos = games.stream()
                .map(game -> toGameDtoForList(game, List.of()))
                .collect(Collectors.toList());
        return PageResponse.of(gameDtos, page, limit, total);
    }

    public PageResponse<GameDto> searchGames(Long userId, String keyword, Long tagId, int page, int limit) {
        int offset = (page - 1) * limit;
        List<Game> games = gameMapper.searchGames(userId, keyword, tagId, offset, limit);
        int total = gameMapper.countSearchResults(userId, keyword, tagId);
        List<GameDto> gameDtos = games.stream()
                .map(game -> toGameDtoForList(game, List.of()))
                .collect(Collectors.toList());
        return PageResponse.of(gameDtos, page, limit, total);
    }

    public GameDto getGameById(Long gameId, Long userId) {
        Game game = gameMapper.findByIdWithDetails(gameId, userId);
        if (game == null) {
            throw new RuntimeException("Game not found");
        }
        
        // Check access permission
        if (!game.getUserId().equals(userId) && !Boolean.TRUE.equals(game.getIsPublic())) {
            throw new RuntimeException("Access denied");
        }
        
        List<Tag> tags = tagMapper.findByGameId(gameId);
        return toGameDto(game, tags);
    }

    @Transactional
    public GameDto createGame(Long userId, String role, GameRequest request) {
        // Validate game data before saving
        ValidationResult validation = validateGameData(request.getGameData());
        if (!validation.isValid()) {
            throw new RuntimeException("Invalid game data: " + String.join(", ", validation.getErrors()));
        }
        // Only ADMIN can create public (Public Library) games
        boolean requestPublic = Boolean.TRUE.equals(request.getIsPublic());
        if (requestPublic && !"ADMIN".equals(role)) {
            throw new RuntimeException("Only administrator can add games to the Public Library");
        }
        Game game = new Game();
        game.setUserId(userId);
        game.setTitle(request.getTitle() != null ? request.getTitle() : "新棋谱");
        game.setRedPlayer(request.getRedPlayer());
        game.setBlackPlayer(request.getBlackPlayer());
        game.setEvent(request.getEvent());
        game.setGameDate(request.getGameDate());
        game.setResult(request.getResult());
        game.setComment(request.getComment());
        game.setGameData(request.getGameData());
        game.setIsPublic(requestPublic);
        gameMapper.insert(game);
        
        // Add tags
        if (request.getTagIds() != null && !request.getTagIds().isEmpty()) {
            for (Long tagId : request.getTagIds()) {
                tagMapper.addTagToGame(game.getId(), tagId);
            }
        }
        
        List<Tag> tags = tagMapper.findByGameId(game.getId());
        return toGameDto(game, tags);
    }

    @Transactional
    public GameDto updateGame(Long gameId, Long userId, String role, GameRequest request) {
        Game existingGame = gameMapper.findById(gameId);
        if (existingGame == null) {
            throw new RuntimeException("Game not found");
        }
        // Public Library games: only ADMIN can update
        if (Boolean.TRUE.equals(existingGame.getIsPublic())) {
            if (!"ADMIN".equals(role)) {
                throw new RuntimeException("Only administrator can modify games in the Public Library");
            }
        } else {
            if (!existingGame.getUserId().equals(userId)) {
                throw new RuntimeException("Access denied");
            }
        }
        
        // Validate game data before saving
        ValidationResult validation = validateGameData(request.getGameData());
        if (!validation.isValid()) {
            throw new RuntimeException("Invalid game data: " + String.join(", ", validation.getErrors()));
        }
        
        // Update fields
        existingGame.setTitle(request.getTitle());
        existingGame.setRedPlayer(request.getRedPlayer());
        existingGame.setBlackPlayer(request.getBlackPlayer());
        existingGame.setEvent(request.getEvent());
        existingGame.setGameDate(request.getGameDate());
        existingGame.setResult(request.getResult());
        existingGame.setComment(request.getComment());
        existingGame.setGameData(request.getGameData());
        // Only ADMIN can set isPublic (add to Public Library)
        if (Boolean.TRUE.equals(request.getIsPublic()) && !"ADMIN".equals(role)) {
            existingGame.setIsPublic(false);
        } else if (request.getIsPublic() != null) {
            existingGame.setIsPublic(request.getIsPublic());
        }
        gameMapper.update(existingGame);
        
        // Update tags
        tagMapper.removeAllTagsFromGame(gameId);
        if (request.getTagIds() != null && !request.getTagIds().isEmpty()) {
            for (Long tagId : request.getTagIds()) {
                tagMapper.addTagToGame(gameId, tagId);
            }
        }
        
        List<Tag> tags = tagMapper.findByGameId(gameId);
        return toGameDto(existingGame, tags);
    }

    @Transactional
    public void deleteGame(Long gameId, Long userId, String role) {
        Game game = gameMapper.findById(gameId);
        if (game == null) {
            throw new RuntimeException("Game not found");
        }
        if (Boolean.TRUE.equals(game.getIsPublic())) {
            if (!"ADMIN".equals(role)) {
                throw new RuntimeException("Only administrator can delete games from the Public Library");
            }
        } else {
            if (!game.getUserId().equals(userId)) {
                throw new RuntimeException("Access denied");
            }
        }
        gameMapper.deleteById(gameId);
    }

    private GameDto toGameDto(Game game, List<Tag> tags) {
        return GameDto.builder()
                .id(game.getId())
                .userId(game.getUserId())
                .username(game.getUsername())
                .title(game.getTitle())
                .redPlayer(game.getRedPlayer())
                .blackPlayer(game.getBlackPlayer())
                .event(game.getEvent())
                .gameDate(game.getGameDate())
                .result(game.getResult())
                .comment(game.getComment())
                .gameData(game.getGameData())
                .isPublic(game.getIsPublic())
                .viewCount(game.getViewCount())
                .tags(tags)
                .isFavorite(game.getIsFavorite())
                .createdAt(game.getCreatedAt())
                .updatedAt(game.getUpdatedAt())
                .build();
    }

    /** For list/search responses: omit gameData to reduce payload and improve load time */
    private GameDto toGameDtoForList(Game game, List<Tag> tags) {
        return GameDto.builder()
                .id(game.getId())
                .userId(game.getUserId())
                .username(game.getUsername())
                .title(game.getTitle())
                .redPlayer(game.getRedPlayer())
                .blackPlayer(game.getBlackPlayer())
                .event(game.getEvent())
                .gameDate(game.getGameDate())
                .result(game.getResult())
                .comment(game.getComment())
                .gameData(null)
                .isPublic(game.getIsPublic())
                .viewCount(game.getViewCount())
                .tags(tags)
                .isFavorite(game.getIsFavorite())
                .createdAt(game.getCreatedAt())
                .updatedAt(game.getUpdatedAt())
                .build();
    }

    /**
     * Validate game data by checking all moves in the move tree.
     * 
     * @param gameDataJson JSON string of GameData
     * @return ValidationResult with any errors found
     */
    public ValidationResult validateGameData(String gameDataJson) {
        if (gameDataJson == null || gameDataJson.trim().isEmpty()) {
            return ValidationResult.failure("Game data is empty");
        }
        
        try {
            JsonNode gameData = objectMapper.readTree(gameDataJson);
            JsonNode rootNode = gameData.get("rootNode");
            
            if (rootNode == null) {
                return ValidationResult.failure("No root node found in game data");
            }
            
            // Validate all moves in the tree
            return validateMoveTree(rootNode);
        } catch (Exception e) {
            return ValidationResult.failure("Failed to parse game data: " + e.getMessage());
        }
    }

    /**
     * Recursively validate all moves in the move tree.
     */
    private ValidationResult validateMoveTree(JsonNode node) {
        ValidationResult result = ValidationResult.success();
        
        try {
            JsonNode moveNode = node.get("move");
            JsonNode positionNode = node.get("position");
            
            // Root node has no move, skip validation
            if (moveNode != null && !moveNode.isNull() && positionNode != null) {
                // Get move coordinates
                JsonNode fromNode = moveNode.get("from");
                JsonNode toNode = moveNode.get("to");
                
                if (fromNode != null && toNode != null) {
                    int fromY = fromNode.get("y").asInt(); // row
                    int fromX = fromNode.get("x").asInt(); // column
                    int toY = toNode.get("y").asInt();     // row
                    int toX = toNode.get("x").asInt();     // column
                    
                    // Note: We validate move format and boundaries
                    // Full move validation would require tracking parent board state
                    // Frontend validation is the primary enforcement layer
                    
                    // Basic boundary check
                    if (fromY < 0 || fromY >= 10 || fromX < 0 || fromX >= 9 ||
                        toY < 0 || toY >= 10 || toX < 0 || toX >= 9) {
                        result.addError("Invalid move coordinates: from (" + fromY + "," + fromX + ") to (" + toY + "," + toX + ")");
                    }
                }
            }
            
            // Recursively validate children
            JsonNode children = node.get("children");
            if (children != null && children.isArray()) {
                for (JsonNode child : children) {
                    ValidationResult childResult = validateMoveTree(child);
                    if (!childResult.isValid()) {
                        result.getErrors().addAll(childResult.getErrors());
                        result.setValid(false);
                    }
                }
            }
        } catch (Exception e) {
            result.addError("Error validating move node: " + e.getMessage());
        }
        
        return result;
    }
}
