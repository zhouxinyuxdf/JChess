package com.jc.xiangqi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Simplified test to reproduce JSON depth issue without Spring context
 */
public class QuickJsonDepthTest {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/xiangqi?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";

    @Test
    public void testJsonDepthLimit_Direct() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        
        System.out.println("=== Testing JSON Depth Limits ===\n");
        
        // Test 1: Depth 50 (should succeed)
        System.out.println("Test 1: Depth 50");
        testDepth(50, mapper, true);
        
        // Test 2: Depth 100 (should succeed)
        System.out.println("\nTest 2: Depth 100");
        testDepth(100, mapper, true);
        
        // Test 3: Depth 101 (should fail)
        System.out.println("\nTest 3: Depth 101");
        testDepth(101, mapper, false);
        
        // Test 4: Depth 110 (should fail)
        System.out.println("\nTest 4: Depth 110");
        testDepth(110, mapper, false);
        
        System.out.println("\n=== Tests Complete ===");
    }

    private void testDepth(int depth, ObjectMapper mapper, boolean shouldSucceed) throws Exception {
        Map<String, Object> data = createNestedStructure(depth);
        String jsonString = mapper.writeValueAsString(data);
        
        System.out.println("  Created nested structure with depth: " + depth);
        System.out.println("  JSON length: " + jsonString.length() + " bytes");
        
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            String sql = "INSERT INTO games (user_id, title, game_data, is_public) VALUES (?, ?, ?, ?)";
            
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setLong(1, 1L);
                stmt.setString(2, "Test - Depth " + depth);
                stmt.setString(3, jsonString);
                stmt.setBoolean(4, false);
                
                int result = stmt.executeUpdate();
                
                if (shouldSucceed) {
                    System.out.println("  ✅ SUCCESS: Inserted into database (ID: " + result + ")");
                    assertTrue(result > 0, "Should insert successfully at depth " + depth);
                } else {
                    System.out.println("  ⚠️  UNEXPECTED: Insert succeeded but should have failed!");
                    fail("Expected to fail at depth " + depth + " but succeeded");
                }
                
            } catch (SQLException e) {
                if (!shouldSucceed && e.getMessage().contains("JSON document exceeds")) {
                    System.out.println("  ✅ EXPECTED FAILURE: " + e.getMessage().substring(0, Math.min(100, e.getMessage().length())));
                    assertTrue(true, "Expected failure at depth " + depth);
                } else {
                    System.out.println("  ❌ UNEXPECTED ERROR: " + e.getMessage());
                    if (shouldSucceed) {
                        throw e;
                    }
                }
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
}
