package com.jc.xiangqi.mapper;

import com.jc.xiangqi.entity.Game;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface GameMapper {
    
    Game findById(@Param("id") Long id);
    
    Game findByIdWithDetails(@Param("id") Long id, @Param("userId") Long userId);
    
    List<Game> findByUserId(@Param("userId") Long userId, 
                            @Param("offset") int offset, 
                            @Param("limit") int limit);
    
    List<Game> findPublicGames(@Param("offset") int offset, @Param("limit") int limit);
    
    List<Game> searchGames(@Param("userId") Long userId,
                           @Param("keyword") String keyword,
                           @Param("tagId") Long tagId,
                           @Param("offset") int offset,
                           @Param("limit") int limit);
    
    int countByUserId(@Param("userId") Long userId);
    
    int countPublicGames();
    
    int countSearchResults(@Param("userId") Long userId,
                          @Param("keyword") String keyword,
                          @Param("tagId") Long tagId);
    
    int insert(Game game);
    
    int update(Game game);
    
    int deleteById(@Param("id") Long id);
    
    int incrementViewCount(@Param("id") Long id);
}
