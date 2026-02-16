package com.jc.xiangqi.engine;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisResult {
    private String positionFen;
    private List<EngineAnalysis> lines;
    private String bestMove;
    private boolean completed;
    private Integer score;      // Centipawn score for trending chart
    private String scoreType;   // "cp" for centipawn or "mate" for mate-in-X
}
