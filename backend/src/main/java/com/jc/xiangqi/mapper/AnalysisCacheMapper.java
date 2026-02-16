package com.jc.xiangqi.mapper;

import com.jc.xiangqi.entity.AnalysisCache;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AnalysisCacheMapper {
    
    AnalysisCache findById(@Param("id") Long id);
    
    AnalysisCache findByPosition(@Param("positionFen") String positionFen,
                                 @Param("depth") Integer depth,
                                 @Param("multiPv") Integer multiPv);
    
    int insert(AnalysisCache analysisCache);
    
    int deleteById(@Param("id") Long id);
    
    int deleteByGameId(@Param("gameId") Long gameId);
}
