package com.jc.xiangqi.engine;

import lombok.Data;
import java.util.List;

@Data
public class EngineAnalysis {
    private int depth;
    private int score;
    private String scoreType; // "cp" (centipawns) or "mate"
    private List<String> pv; // Principal variation
    private long nodes;
    private long time;
    private long nps;
    /** Win/Draw/Loss in per-mille (0-1000) when UCI_ShowWDL is enabled */
    private Integer wdlWin;
    private Integer wdlDraw;
    private Integer wdlLoss;
}
