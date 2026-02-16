package com.jc.xiangqi.controller;

import com.jc.xiangqi.dto.ApiResponse;
import com.jc.xiangqi.engine.AnalysisResult;
import com.jc.xiangqi.engine.EngineOptions;
import com.jc.xiangqi.service.EngineService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/engine")
@RequiredArgsConstructor
public class EngineController {

    private final EngineService engineService;

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("available", engineService.isEngineAvailable());
        status.put("engine", "Pikafish");
        
        return ResponseEntity.ok(ApiResponse.success(status));
    }

    @PostMapping("/analyze")
    public ResponseEntity<ApiResponse<AnalysisResult>> analyze(
            @RequestParam String fen,
            @RequestParam(defaultValue = "20") int depth,
            @RequestParam(defaultValue = "3") int multiPv,
            @RequestParam(required = false) Long gameId,
            @RequestParam(required = false) Integer threads,
            @RequestParam(required = false) Integer hash,
            @RequestParam(required = false) Boolean showWDL,
            @RequestParam(required = false) Boolean ponder,
            @RequestParam(required = false) Integer moveOverhead) {
        try {
            if (!engineService.isEngineAvailable()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Engine is not available"));
            }
            
            // Build engine options
            EngineOptions options = EngineOptions.builder()
                    .threads(threads)
                    .hash(hash)
                    .showWDL(showWDL)
                    .ponder(ponder)
                    .moveOverhead(moveOverhead)
                    .build();
            
            AnalysisResult result = engineService.analyze(fen, depth, multiPv, gameId, options);
            return ResponseEntity.ok(ApiResponse.success(result));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Analysis failed: " + e.getMessage()));
        }
    }

    @PostMapping("/stop")
    public ResponseEntity<ApiResponse<Void>> stopAnalysis() {
        try {
            engineService.stopAnalysis();
            return ResponseEntity.ok(ApiResponse.success("Analysis stopped", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to stop analysis: " + e.getMessage()));
        }
    }

    /**
     * Get engine move for human vs engine mode
     * Uses time-based search for more natural play
     */
    @PostMapping("/play")
    public ResponseEntity<ApiResponse<AnalysisResult>> getEngineMove(
            @RequestParam String fen,
            @RequestParam(defaultValue = "2000") int thinkTime) {
        try {
            if (!engineService.isEngineAvailable()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Engine is not available"));
            }
            
            AnalysisResult result = engineService.getEngineMove(fen, thinkTime);
            return ResponseEntity.ok(ApiResponse.success(result));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Engine move failed: " + e.getMessage()));
        }
    }
}
