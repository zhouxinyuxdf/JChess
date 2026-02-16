package com.jc.xiangqi.service;

import com.jc.xiangqi.dto.GameDto;
import com.jc.xiangqi.dto.PageResponse;
import com.jc.xiangqi.entity.Favorite;
import com.jc.xiangqi.entity.Game;
import com.jc.xiangqi.entity.Tag;
import com.jc.xiangqi.mapper.FavoriteMapper;
import com.jc.xiangqi.mapper.GameMapper;
import com.jc.xiangqi.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final GameMapper gameMapper;
    private final TagMapper tagMapper;

    public PageResponse<GameDto> getFavoriteGames(Long userId, int page, int limit) {
        int offset = (page - 1) * limit;
        List<Game> games = favoriteMapper.findFavoriteGamesByUserId(userId, offset, limit);
        int total = favoriteMapper.countByUserId(userId);
        
        List<GameDto> gameDtos = games.stream()
                .map(game -> {
                    List<Tag> tags = tagMapper.findByGameId(game.getId());
                    return toGameDto(game, tags, true);
                })
                .collect(Collectors.toList());
        
        return PageResponse.of(gameDtos, page, limit, total);
    }

    @Transactional
    public void addFavorite(Long userId, Long gameId) {
        // Check if game exists
        Game game = gameMapper.findById(gameId);
        if (game == null) {
            throw new RuntimeException("Game not found");
        }
        
        // Check access permission
        if (!game.getUserId().equals(userId) && !Boolean.TRUE.equals(game.getIsPublic())) {
            throw new RuntimeException("Access denied");
        }

        // Check if already favorited
        Favorite existing = favoriteMapper.findByUserIdAndGameId(userId, gameId);
        if (existing != null) {
            throw new RuntimeException("Game already in favorites");
        }

        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setGameId(gameId);
        favoriteMapper.insert(favorite);
    }

    @Transactional
    public void removeFavorite(Long userId, Long gameId) {
        Favorite existing = favoriteMapper.findByUserIdAndGameId(userId, gameId);
        if (existing == null) {
            throw new RuntimeException("Game not in favorites");
        }
        
        favoriteMapper.deleteByUserIdAndGameId(userId, gameId);
    }

    public boolean isFavorite(Long userId, Long gameId) {
        return favoriteMapper.findByUserIdAndGameId(userId, gameId) != null;
    }

    private GameDto toGameDto(Game game, List<Tag> tags, boolean isFavorite) {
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
                .isPublic(game.getIsPublic())
                .tags(tags)
                .isFavorite(isFavorite)
                .createdAt(game.getCreatedAt())
                .updatedAt(game.getUpdatedAt())
                .build();
    }
}
