package com.jc.xiangqi.mapper;

import com.jc.xiangqi.dto.GameTagJoin;
import com.jc.xiangqi.entity.Tag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TagMapper {

    Tag findById(@Param("id") Long id);

    Tag findByUserIdAndName(@Param("userId") Long userId, @Param("name") String name);

    List<Tag> findByUserId(@Param("userId") Long userId);

    List<Tag> findByGameId(@Param("gameId") Long gameId);

    /** Batch load tags for multiple games (avoids N+1). Returns (gameId, tag) pairs. */
    List<GameTagJoin> findTagsByGameIds(@Param("gameIds") List<Long> gameIds);
    
    int insert(Tag tag);
    
    int update(Tag tag);
    
    int deleteById(@Param("id") Long id);
    
    int addTagToGame(@Param("gameId") Long gameId, @Param("tagId") Long tagId);
    
    int removeTagFromGame(@Param("gameId") Long gameId, @Param("tagId") Long tagId);
    
    int removeAllTagsFromGame(@Param("gameId") Long gameId);
}
