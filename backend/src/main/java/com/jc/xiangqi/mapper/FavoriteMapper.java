package com.jc.xiangqi.mapper;

import com.jc.xiangqi.entity.Favorite;
import com.jc.xiangqi.entity.Game;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FavoriteMapper {
    
    Favorite findById(@Param("id") Long id);
    
    Favorite findByUserIdAndGameId(@Param("userId") Long userId, @Param("gameId") Long gameId);
    
    List<Game> findFavoriteGamesByUserId(@Param("userId") Long userId,
                                          @Param("offset") int offset,
                                          @Param("limit") int limit);
    
    int countByUserId(@Param("userId") Long userId);
    
    int insert(Favorite favorite);
    
    int deleteByUserIdAndGameId(@Param("userId") Long userId, @Param("gameId") Long gameId);
}
