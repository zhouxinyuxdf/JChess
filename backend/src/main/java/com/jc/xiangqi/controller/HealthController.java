package com.jc.xiangqi.controller;

import com.jc.xiangqi.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/api/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> healthInfo = new HashMap<>();
        healthInfo.put("status", "ok");
        healthInfo.put("timestamp", LocalDateTime.now());
        healthInfo.put("service", "xiangqi-api");
        
        return ResponseEntity.ok(ApiResponse.success(healthInfo));
    }
}
