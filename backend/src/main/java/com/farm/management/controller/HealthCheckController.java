package com.farm.management.controller;

import com.farm.management.dto.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "Health Check", description = "Kiểm tra tình trạng hoạt động của API Backend")
public class HealthCheckController {

    @GetMapping("/health")
    @Operation(summary = "Kiểm tra trạng thái server", description = "Endpoint công khai để kiểm tra server có đang hoạt động hay không")
    public ResponseEntity<ApiResponse<Map<String, Object>>> healthCheck() {
        Map<String, Object> status = new HashMap<>();
        status.put("status", "UP");
        status.put("service", "Pigit Farm Management Backend");
        status.put("version", "1.0.0");
        status.put("timestamp", LocalDateTime.now());
        return ResponseEntity.ok(ApiResponse.success("Hệ thống hoạt động bình thường", status));
    }
}
