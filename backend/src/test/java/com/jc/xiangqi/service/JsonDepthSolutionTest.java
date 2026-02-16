package com.jc.xiangqi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jc.xiangqi.util.JsonDepthValidator;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test to verify the LONGTEXT solution for JSON depth issue
 * Run this AFTER applying the migration: fix_json_depth_limit.sql
 */
public class JsonDepthSolutionTest {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/xiangqi?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";

    @Test
    public void testLongTextSolution_DeepNesting() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        
        System.out.println("=== Testing LONGTEXT Solution ===\n");
        
        // Test depths that previously failed with JSON column type
        int[] testDepths = {100, 110, 120, 150};
        
        for (int depth : testDepths) {
            testDeepStructure(depth, mapper);
        }
        
        System.out.println("\n=== All Tests Passed ===");
        System.out.println("✅ LONGTEXT column type successfully handles deep JSON structures");
    }

    @Test
    public void testJsonDepthValidator() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        
        System.out.println("=== Testing JSON Depth Validator ===\n");
        
        // Test various depths
        int[] testDepths = {50, 80, 95, 100, 110};
        
        for (int depth : testDepths) {
            Map<String, Object> data = createNestedStructure(depth);
            String jsonString = mapper.writeValueAsString(data);
            
            JsonDepthValidator.ValidationResult result = JsonDepthValidator.validate(jsonString);
            
            System.out.println("Depth " + depth + ":");
            System.out.println("  Calculated depth: " + result.getDepth());
            System.out.println("  Valid: " + result.isValid());
            System.out.println("  Warning: " + result.shouldWarn());
            System.out.println("  Message: " + result.getMessage());
            System.out.println();
        }
    }

    @Test
    public void testRealisticGameTree() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        
        System.out.println("=== Testing Realistic Game Tree ===\n");
        
        // Create a game tree that mimics real usage
        // 100 moves with 3 variations per move = potential depth of 300+
        Map<String, Object> gameData = createRealisticGameTree();
        String jsonString = mapper.writeValueAsString(gameData);
        
        System.out.println("Game tree created:");
        System.out.println("  JSON size: " + jsonString.length() + " bytes");
        
        // Validate depth
        JsonDepthValidator.ValidationResult validation = JsonDepthValidator.validate(jsonString);
        System.out.println("  " + validation.getMessage());
        
        // Try to insert
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            String sql = "INSERT INTO games (user_id, title, game_data, is_public) VALUES (?, ?, ?, ?)";
            
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setLong(1, 1L);
                stmt.setString(2, "Test - Realistic Game Tree");
                stmt.setString(3, jsonString);
                stmt.setBoolean(4, false);
                
                int result = stmt.executeUpdate();
                System.out.println("  ✅ Successfully inserted game with complex tree structure");
                assertTrue(result > 0, "Should insert successfully");
                
            }
        }
    }

    private void testDeepStructure(int depth, ObjectMapper mapper) throws Exception {
        Map<String, Object> data = createNestedStructure(depth);
        String jsonString = mapper.writeValueAsString(data);
        
        System.out.println("Testing depth " + depth + ":");
        System.out.println("  JSON length: " + jsonString.length() + " bytes");
        
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            String sql = "INSERT INTO games (user_id, title, game_data, is_public) VALUES (?, ?, ?, ?)";
            
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setLong(1, 1L);
                stmt.setString(2, "Test - Depth " + depth);
                stmt.setString(3, jsonString);
                stmt.setBoolean(4, false);
                
                int result = stmt.executeUpdate();
                System.out.println("  ✅ SUCCESS: Inserted into database");
                assertTrue(result > 0, "Should insert successfully at depth " + depth);
                
            } catch (SQLException e) {
                System.out.println("  ❌ FAILED: " + e.getMessage());
                fail("Should not fail with LONGTEXT column type: " + e.getMessage());
            }
        }
    }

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

    private Map<String, Object> createRealisticGameTree() {
        Map<String, Object> root = new HashMap<>();
        root.put("initialFen", "rnbakabnr/9/1c5c1/p1p1p1p1p/9/9/P1P1P1P1P/1C5C1/9/RNBAKABNR w - - 0 1");
        root.put("currentMoveIndex", 0);
        root.put("metadata", Map.of(
                "created", System.currentTimeMillis(),
                "version", "1.0"
        ));
        
        // Create a main line of 50 moves
        Map<String, Object> currentMove = null;
        Map<String, Object> firstMove = null;
        
        for (int i = 0; i < 50; i++) {
            Map<String, Object> move = new HashMap<>();
            move.put("from", "a" + (i % 9 + 1));
            move.put("to", "b" + (i % 9 + 1));
            move.put("piece", i % 2 == 0 ? "Pawn" : "Knight");
            move.put("fen", "fen-" + i);
            move.put("moveNumber", i + 1);
            move.put("comment", "Move " + (i + 1));
            
            // Add 2 variations for every 10th move
            if (i % 10 == 0 && i > 0) {
                Map<String, Object>[] variations = new Map[2];
                for (int v = 0; v < 2; v++) {
                    Map<String, Object> variation = new HashMap<>();
                    variation.put("from", "c" + (v + 1));
                    variation.put("to", "d" + (v + 1));
                    variation.put("comment", "Variation " + (v + 1));
                    variations[v] = variation;
                }
                move.put("variations", variations);
            }
            
            if (firstMove == null) {
                firstMove = move;
            }
            
            if (currentMove != null) {
                currentMove.put("next", move);
            }
            
            currentMove = move;
        }
        
        root.put("moves", firstMove);
        return root;
    }
}
