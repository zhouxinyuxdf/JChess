package com.jc.xiangqi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jc.xiangqi.dto.GameRequest;
import com.jc.xiangqi.entity.Game;
import com.jc.xiangqi.mapper.GameMapper;
import com.jc.xiangqi.mapper.TagMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
public class GameServiceJsonDepthTest {

    @Autowired
    private GameMapper gameMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String LOG_PATH = "/Users/zhouxinyu/CursorProjects/jc/.cursor/debug.log";

    @BeforeEach
    public void setup() {
        // Clear previous log entries
        try {
            Files.deleteIfExists(Paths.get(LOG_PATH));
        } catch (IOException e) {
            // Ignore if file doesn't exist
        }
    }

    @Test
    public void testJsonDepthLimit_SimpleNestedStructure() throws Exception {
        // #region agent log
        log("testJsonDepthLimit_SimpleNestedStructure", "Test started", "A", Map.of("maxDepth", 100));
        // #endregion
        
        // Create a simple nested structure (depth = 10)
        Map<String, Object> gameData = createNestedStructure(10);
        String jsonString = objectMapper.writeValueAsString(gameData);
        
        // #region agent log
        log("testJsonDepthLimit_SimpleNestedStructure", "Simple structure created", "A", Map.of("depth", 10, "jsonLength", jsonString.length()));
        // #endregion
        
        Game game = createTestGame(jsonString);
        
        try {
            gameMapper.insert(game);
            // #region agent log
            log("testJsonDepthLimit_SimpleNestedStructure", "Insert successful", "A", Map.of("gameId", game.getId(), "depth", 10));
            // #endregion
            assertNotNull(game.getId(), "Game should be inserted successfully with depth 10");
        } catch (Exception e) {
            // #region agent log
            log("testJsonDepthLimit_SimpleNestedStructure", "Insert failed", "A", Map.of("depth", 10, "error", e.getMessage()));
            // #endregion
            fail("Should not fail with depth 10: " + e.getMessage());
        }
    }

    @Test
    public void testJsonDepthLimit_DeepNestedStructure() throws Exception {
        // #region agent log
        log("testJsonDepthLimit_DeepNestedStructure", "Test started", "A", Map.of("targetDepth", 110));
        // #endregion
        
        // Create a deeply nested structure (depth = 110, exceeds MySQL limit of 100)
        Map<String, Object> gameData = createNestedStructure(110);
        String jsonString = objectMapper.writeValueAsString(gameData);
        
        // #region agent log
        log("testJsonDepthLimit_DeepNestedStructure", "Deep structure created", "A", Map.of("depth", 110, "jsonLength", jsonString.length()));
        // #endregion
        
        Game game = createTestGame(jsonString);
        
        // #region agent log
        log("testJsonDepthLimit_DeepNestedStructure", "Attempting insert", "A", Map.of("depth", 110));
        // #endregion
        
        Exception exception = assertThrows(Exception.class, () -> {
            gameMapper.insert(game);
        });
        
        // #region agent log
        log("testJsonDepthLimit_DeepNestedStructure", "Exception caught", "A", Map.of("exceptionType", exception.getClass().getName(), "message", exception.getMessage(), "contains_depth_error", exception.getMessage().contains("JSON document exceeds")));
        // #endregion
        
        assertTrue(exception.getMessage().contains("JSON document exceeds"), 
                "Should fail with JSON depth error");
    }

    @Test
    public void testJsonDepthLimit_GameTreeWithBranches() throws Exception {
        // #region agent log
        log("testJsonDepthLimit_GameTreeWithBranches", "Test started", "C,E", Map.of("description", "Testing realistic game tree with branches"));
        // #endregion
        
        // Create a realistic game tree structure with moves and branches
        Map<String, Object> gameData = createGameTreeWithBranches(50, 3);
        String jsonString = objectMapper.writeValueAsString(gameData);
        
        // #region agent log
        log("testJsonDepthLimit_GameTreeWithBranches", "Game tree created", "C,E", Map.of("moveDepth", 50, "branchesPerMove", 3, "jsonLength", jsonString.length(), "estimatedDepth", "50*3 nested levels"));
        // #endregion
        
        Game game = createTestGame(jsonString);
        
        try {
            // #region agent log
            log("testJsonDepthLimit_GameTreeWithBranches", "Attempting insert", "C,E", Map.of("description", "Before insert"));
            // #endregion
            
            gameMapper.insert(game);
            
            // #region agent log
            log("testJsonDepthLimit_GameTreeWithBranches", "Insert successful", "C,E", Map.of("gameId", game.getId(), "result", "success"));
            // #endregion
        } catch (Exception e) {
            // #region agent log
            log("testJsonDepthLimit_GameTreeWithBranches", "Insert failed", "C,E", Map.of("error", e.getMessage(), "containsDepthError", e.getMessage().contains("JSON document exceeds")));
            // #endregion
            
            // If it fails, it confirms hypothesis C
            assertTrue(e.getMessage().contains("JSON document exceeds"), 
                    "Failure should be due to JSON depth: " + e.getMessage());
        }
    }

    @Test
    public void testJsonDepthLimit_CircularReferencePrevention() throws Exception {
        // #region agent log
        log("testJsonDepthLimit_CircularReferencePrevention", "Test started", "D", Map.of("description", "Testing if circular references cause depth issues"));
        // #endregion
        
        // Create structure that might have circular-like patterns
        Map<String, Object> root = new HashMap<>();
        Map<String, Object> current = root;
        
        for (int i = 0; i < 50; i++) {
            Map<String, Object> child = new HashMap<>();
            child.put("moveNumber", i);
            child.put("fen", "test-fen-" + i);
            // Add a "parent reference" (just the ID, not actual object to avoid real circular reference)
            child.put("parentId", i > 0 ? (i - 1) : null);
            current.put("child", child);
            current = child;
        }
        
        String jsonString = objectMapper.writeValueAsString(root);
        
        // #region agent log
        log("testJsonDepthLimit_CircularReferencePrevention", "Structure created", "D", Map.of("iterations", 50, "jsonLength", jsonString.length(), "hasParentReferences", true));
        // #endregion
        
        Game game = createTestGame(jsonString);
        
        try {
            gameMapper.insert(game);
            // #region agent log
            log("testJsonDepthLimit_CircularReferencePrevention", "Insert successful", "D", Map.of("gameId", game.getId()));
            // #endregion
        } catch (Exception e) {
            // #region agent log
            log("testJsonDepthLimit_CircularReferencePrevention", "Insert failed", "D", Map.of("error", e.getMessage()));
            // #endregion
            fail("Parent references should not cause depth issues: " + e.getMessage());
        }
    }

    @Test
    public void testJsonDepthLimit_FindThreshold() throws Exception {
        // #region agent log
        log("testJsonDepthLimit_FindThreshold", "Test started", "A", Map.of("description", "Finding exact depth threshold"));
        // #endregion
        
        // Test different depths to find the exact threshold
        int[] testDepths = {80, 90, 95, 98, 99, 100, 101, 102};
        
        for (int depth : testDepths) {
            Map<String, Object> gameData = createNestedStructure(depth);
            String jsonString = objectMapper.writeValueAsString(gameData);
            Game game = createTestGame(jsonString);
            
            // #region agent log
            log("testJsonDepthLimit_FindThreshold", "Testing depth", "A", Map.of("depth", depth, "jsonLength", jsonString.length()));
            // #endregion
            
            try {
                gameMapper.insert(game);
                // #region agent log
                log("testJsonDepthLimit_FindThreshold", "Insert successful", "A", Map.of("depth", depth, "gameId", game.getId()));
                // #endregion
                
                // Clean up
                gameMapper.deleteById(game.getId());
            } catch (Exception e) {
                // #region agent log
                log("testJsonDepthLimit_FindThreshold", "Insert failed at depth", "A", Map.of("depth", depth, "error", e.getMessage(), "isDepthError", e.getMessage().contains("JSON document exceeds")));
                // #endregion
                
                // Once we hit the limit, no need to test further
                if (e.getMessage().contains("JSON document exceeds")) {
                    assertTrue(depth >= 100, "Expected to fail at or above depth 100, but failed at " + depth);
                    break;
                }
            }
        }
    }

    // Helper methods

    private Map<String, Object> createNestedStructure(int depth) {
        Map<String, Object> root = new HashMap<>();
        Map<String, Object> current = root;
        
        for (int i = 0; i < depth; i++) {
            Map<String, Object> child = new HashMap<>();
            current.put("level" + i, child);
            current = child;
        }
        
        current.put("value", "leaf");
        return root;
    }

    private Map<String, Object> createGameTreeWithBranches(int moveDepth, int branchesPerLevel) {
        Map<String, Object> root = new HashMap<>();
        root.put("initialFen", "rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR w - - 0 1");
        root.put("moves", createMoveBranch(0, moveDepth, branchesPerLevel));
        return root;
    }

    private Map<String, Object> createMoveBranch(int currentDepth, int maxDepth, int branchCount) {
        if (currentDepth >= maxDepth) {
            return null;
        }
        
        Map<String, Object> move = new HashMap<>();
        move.put("from", "a1");
        move.put("to", "a2");
        move.put("fen", "fen-" + currentDepth);
        move.put("comment", "Move at depth " + currentDepth);
        
        // Add branches (variations)
        if (branchCount > 0) {
            Map<String, Object>[] branches = new Map[branchCount];
            for (int i = 0; i < branchCount; i++) {
                Map<String, Object> branch = createMoveBranch(currentDepth + 1, maxDepth, branchCount - 1);
                if (branch != null) {
                    branches[i] = branch;
                }
            }
            move.put("variations", branches);
        }
        
        // Add next move in main line
        Map<String, Object> nextMove = createMoveBranch(currentDepth + 1, maxDepth, branchCount);
        if (nextMove != null) {
            move.put("next", nextMove);
        }
        
        return move;
    }

    private Game createTestGame(String gameData) {
        Game game = new Game();
        game.setUserId(1L);
        game.setTitle("Test Game - JSON Depth Test");
        game.setRedPlayer("Red Player");
        game.setBlackPlayer("Black Player");
        game.setEvent("Test Event");
        game.setGameDate(LocalDate.now());
        game.setResult("unknown");
        game.setComment("Testing JSON depth limits");
        game.setGameData(gameData);
        game.setIsPublic(false);
        return game;
    }

    private void log(String location, String message, String hypothesisId, Map<String, Object> data) {
        try {
            Map<String, Object> logEntry = new HashMap<>();
            logEntry.put("timestamp", System.currentTimeMillis());
            logEntry.put("location", location);
            logEntry.put("message", message);
            logEntry.put("hypothesisId", hypothesisId);
            logEntry.put("data", data);
            
            String logLine = objectMapper.writeValueAsString(logEntry) + "\n";
            Files.write(Paths.get(LOG_PATH), logLine.getBytes(), 
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Failed to write log: " + e.getMessage());
        }
    }
}
