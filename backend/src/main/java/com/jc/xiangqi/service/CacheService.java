package com.jc.xiangqi.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String USER_PREFIX = "user:";
    private static final String GAME_PREFIX = "game:";
    private static final String SESSION_PREFIX = "session:";
    
    private static final long USER_CACHE_TTL = 1; // hours
    private static final long GAME_CACHE_TTL = 4; // hours
    private static final long SESSION_TTL = 24; // hours

    // User caching
    public void cacheUser(Long userId, Object userData) {
        try {
            String key = USER_PREFIX + userId;
            redisTemplate.opsForValue().set(key, userData, USER_CACHE_TTL, TimeUnit.HOURS);
            log.debug("Cached user: {}", userId);
        } catch (Exception e) {
            log.warn("Failed to cache user {}: {}", userId, e.getMessage());
        }
    }

    public Object getCachedUser(Long userId) {
        try {
            String key = USER_PREFIX + userId;
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("Failed to get cached user {}: {}", userId, e.getMessage());
            return null;
        }
    }

    public void evictUser(Long userId) {
        try {
            String key = USER_PREFIX + userId;
            redisTemplate.delete(key);
            log.debug("Evicted user cache: {}", userId);
        } catch (Exception e) {
            log.warn("Failed to evict user cache {}: {}", userId, e.getMessage());
        }
    }

    // Game caching
    public void cacheGame(Long gameId, Object gameData) {
        try {
            String key = GAME_PREFIX + gameId;
            redisTemplate.opsForValue().set(key, gameData, GAME_CACHE_TTL, TimeUnit.HOURS);
            log.debug("Cached game: {}", gameId);
        } catch (Exception e) {
            log.warn("Failed to cache game {}: {}", gameId, e.getMessage());
        }
    }

    public Object getCachedGame(Long gameId) {
        try {
            String key = GAME_PREFIX + gameId;
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("Failed to get cached game {}: {}", gameId, e.getMessage());
            return null;
        }
    }

    public void evictGame(Long gameId) {
        try {
            String key = GAME_PREFIX + gameId;
            redisTemplate.delete(key);
            log.debug("Evicted game cache: {}", gameId);
        } catch (Exception e) {
            log.warn("Failed to evict game cache {}: {}", gameId, e.getMessage());
        }
    }

    // Session management
    public void storeSession(String sessionId, Object sessionData) {
        try {
            String key = SESSION_PREFIX + sessionId;
            redisTemplate.opsForValue().set(key, sessionData, SESSION_TTL, TimeUnit.HOURS);
            log.debug("Stored session: {}", sessionId);
        } catch (Exception e) {
            log.warn("Failed to store session {}: {}", sessionId, e.getMessage());
        }
    }

    public Object getSession(String sessionId) {
        try {
            String key = SESSION_PREFIX + sessionId;
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("Failed to get session {}: {}", sessionId, e.getMessage());
            return null;
        }
    }

    public void invalidateSession(String sessionId) {
        try {
            String key = SESSION_PREFIX + sessionId;
            redisTemplate.delete(key);
            log.debug("Invalidated session: {}", sessionId);
        } catch (Exception e) {
            log.warn("Failed to invalidate session {}: {}", sessionId, e.getMessage());
        }
    }

    public void extendSession(String sessionId) {
        try {
            String key = SESSION_PREFIX + sessionId;
            redisTemplate.expire(key, SESSION_TTL, TimeUnit.HOURS);
            log.debug("Extended session: {}", sessionId);
        } catch (Exception e) {
            log.warn("Failed to extend session {}: {}", sessionId, e.getMessage());
        }
    }

    // Generic caching
    public void set(String key, Object value, long ttl, TimeUnit unit) {
        try {
            redisTemplate.opsForValue().set(key, value, ttl, unit);
        } catch (Exception e) {
            log.warn("Failed to set cache {}: {}", key, e.getMessage());
        }
    }

    public Object get(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("Failed to get cache {}: {}", key, e.getMessage());
            return null;
        }
    }

    public void delete(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Failed to delete cache {}: {}", key, e.getMessage());
        }
    }

    public boolean exists(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            log.warn("Failed to check cache existence {}: {}", key, e.getMessage());
            return false;
        }
    }
}
