package com.jc.xiangqi.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

/**
 * Utility class to validate JSON depth before database insertion
 * MySQL has a hardcoded limit of 100 levels for JSON documents
 */
@Slf4j
public class JsonDepthValidator {

    // MySQL JSON depth limit (conservative estimate based on testing)
    private static final int MYSQL_JSON_DEPTH_LIMIT = 95;
    
    // Warning threshold (warn before hitting the limit)
    private static final int WARNING_THRESHOLD = 80;

    /**
     * Calculate the maximum depth of a JSON string
     * 
     * @param jsonString The JSON string to analyze
     * @return The maximum nesting depth
     * @throws Exception if JSON parsing fails
     */
    public static int calculateDepth(String jsonString) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode rootNode = mapper.readTree(jsonString);
        return calculateNodeDepth(rootNode, 1);
    }

    /**
     * Recursively calculate the depth of a JSON node
     */
    private static int calculateNodeDepth(JsonNode node, int currentDepth) {
        if (node == null || node.isNull() || node.isValueNode()) {
            return currentDepth;
        }

        int maxChildDepth = currentDepth;

        if (node.isArray()) {
            for (JsonNode child : node) {
                maxChildDepth = Math.max(maxChildDepth, calculateNodeDepth(child, currentDepth + 1));
            }
        } else if (node.isObject()) {
            // Iterate over object fields using iterator instead of lambda
            var fields = node.fields();
            while (fields.hasNext()) {
                var entry = fields.next();
                int childDepth = calculateNodeDepth(entry.getValue(), currentDepth + 1);
                maxChildDepth = Math.max(maxChildDepth, childDepth);
            }
        }

        return maxChildDepth;
    }

    /**
     * Validate if JSON depth is within MySQL limits
     * 
     * @param jsonString The JSON string to validate
     * @return ValidationResult containing depth and whether it's valid
     */
    public static ValidationResult validate(String jsonString) {
        try {
            int depth = calculateDepth(jsonString);
            boolean isValid = depth < MYSQL_JSON_DEPTH_LIMIT;
            boolean shouldWarn = depth >= WARNING_THRESHOLD;
            
            if (!isValid) {
                log.error("JSON depth ({}) exceeds MySQL limit ({})", depth, MYSQL_JSON_DEPTH_LIMIT);
            } else if (shouldWarn) {
                log.warn("JSON depth ({}) is approaching MySQL limit ({})", depth, MYSQL_JSON_DEPTH_LIMIT);
            }
            
            return new ValidationResult(depth, isValid, shouldWarn);
        } catch (Exception e) {
            log.error("Error validating JSON depth", e);
            return new ValidationResult(-1, false, false);
        }
    }

    /**
     * Result of JSON depth validation
     */
    public static class ValidationResult {
        private final int depth;
        private final boolean valid;
        private final boolean warning;

        public ValidationResult(int depth, boolean valid, boolean warning) {
            this.depth = depth;
            this.valid = valid;
            this.warning = warning;
        }

        public int getDepth() {
            return depth;
        }

        public boolean isValid() {
            return valid;
        }

        public boolean shouldWarn() {
            return warning;
        }

        public String getMessage() {
            if (!valid) {
                return String.format("JSON depth (%d) exceeds MySQL limit (%d). Consider flattening the data structure.", 
                        depth, MYSQL_JSON_DEPTH_LIMIT);
            } else if (warning) {
                return String.format("JSON depth (%d) is approaching the limit (%d). Consider simplifying the structure.", 
                        depth, MYSQL_JSON_DEPTH_LIMIT);
            } else {
                return String.format("JSON depth (%d) is within safe limits.", depth);
            }
        }
    }
}
