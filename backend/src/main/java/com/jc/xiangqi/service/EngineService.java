package com.jc.xiangqi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jc.xiangqi.engine.AnalysisResult;
import com.jc.xiangqi.engine.EngineOptions;
import com.jc.xiangqi.engine.PikafishEngine;
import com.jc.xiangqi.entity.AnalysisCache;
import com.jc.xiangqi.mapper.AnalysisCacheMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class EngineService {

    private final PikafishEngine pikafishEngine;
    private final AnalysisCacheMapper analysisCacheMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String CACHE_PREFIX = "analysis:";
    private static final long CACHE_TTL = 24; // hours

    public boolean isEngineAvailable() {
        return pikafishEngine.isAvailable();
    }

    public AnalysisResult analyze(String fen, int depth, int multiPv, Long gameId, EngineOptions options) {
        // Check Redis cache first (only cache when using default options)
        String cacheKey = getCacheKey(fen, depth, multiPv);
        if (options == null || isDefaultOptions(options)) {
            AnalysisResult cached = getCachedResult(cacheKey);
            if (cached != null) {
                log.debug("Analysis cache hit for FEN: {}", fen);
                return cached;
            }

            // Check database cache
            AnalysisCache dbCache = analysisCacheMapper.findByPosition(fen, depth, multiPv);
            if (dbCache != null) {
                try {
                    AnalysisResult result = objectMapper.readValue(dbCache.getAnalysisData(), AnalysisResult.class);
                    // Also store in Redis for faster access
                    cacheResult(cacheKey, result);
                    return result;
                } catch (JsonProcessingException e) {
                    log.error("Error parsing cached analysis data", e);
                }
            }
        }

        // Perform new analysis
        try {
            AnalysisResult result = pikafishEngine.analyze(fen, depth, multiPv, options);
            
            // Cache the result only if using default options
            if (options == null || isDefaultOptions(options)) {
                cacheResult(cacheKey, result);
                saveToDatabaseCache(fen, depth, multiPv, gameId, result);
            }
            
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Analysis interrupted");
        }
    }

    private boolean isDefaultOptions(EngineOptions options) {
        return (options.getThreads() == null || options.getThreads() == 8) &&
               (options.getHash() == null || options.getHash() == 2048) &&
               (options.getShowWDL() == null || !options.getShowWDL()) &&
               (options.getPonder() == null || !options.getPonder()) &&
               (options.getMoveOverhead() == null);
    }

    public void stopAnalysis() {
        pikafishEngine.stopAnalysis();
    }

    /**
     * Get engine move for human vs engine mode
     * No caching - we want fresh analysis each time
     */
    public AnalysisResult getEngineMove(String fen, int thinkTimeMs) {
        try {
            return pikafishEngine.analyzeWithTime(fen, thinkTimeMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Engine move calculation interrupted");
        }
    }

    private String getCacheKey(String fen, int depth, int multiPv) {
        return CACHE_PREFIX + fen.hashCode() + ":" + depth + ":" + multiPv;
    }

    private AnalysisResult getCachedResult(String cacheKey) {
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                return objectMapper.convertValue(cached, AnalysisResult.class);
            }
        } catch (Exception e) {
            log.warn("Error reading from Redis cache: {}", e.getMessage());
        }
        return null;
    }

    private void cacheResult(String cacheKey, AnalysisResult result) {
        try {
            redisTemplate.opsForValue().set(cacheKey, result, CACHE_TTL, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("Error writing to Redis cache: {}", e.getMessage());
        }
    }

    private void saveToDatabaseCache(String fen, int depth, int multiPv, Long gameId, AnalysisResult result) {
        try {
            AnalysisCache cache = new AnalysisCache();
            cache.setPositionFen(fen);
            cache.setDepth(depth);
            cache.setMultiPv(multiPv);
            cache.setGameId(gameId);
            cache.setAnalysisData(objectMapper.writeValueAsString(result));
            analysisCacheMapper.insert(cache);
        } catch (Exception e) {
            log.warn("Error saving analysis to database: {}", e.getMessage());
        }
    }
}
