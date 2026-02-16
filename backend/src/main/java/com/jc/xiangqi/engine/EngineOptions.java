package com.jc.xiangqi.engine;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EngineOptions {
    private Integer threads;
    private Integer hash;
    private Boolean ponder;
    private Boolean showWDL;
    private Integer moveOverhead;
}
