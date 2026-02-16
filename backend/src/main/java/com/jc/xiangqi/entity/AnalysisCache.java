package com.jc.xiangqi.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AnalysisCache {
    private Long id;
    private Long gameId;
    private String positionFen;
    private String analysisData; // JSON string
    private Integer depth;
    private Integer multiPv;
    private LocalDateTime createdAt;
}
