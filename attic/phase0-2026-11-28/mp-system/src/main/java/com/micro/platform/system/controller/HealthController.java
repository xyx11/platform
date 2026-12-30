package com.micro.platform.system.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.Status;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查控制器
 */
@RestController
@RequestMapping("/health")
public class HealthController {

    @Autowired
    private HealthIndicator healthIndicator;

    /**
     * 健康检查接口
     * @return 健康检查结果
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        Health health = healthIndicator.health();
        Map<String, Object> response = new HashMap<>();
        response.put("status", health.getStatus().getCode());
        response.put("details", health.getDetails());
        response.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(response);
    }

    /**
     * 健康检查详细信息接口
     * @return 详细健康检查结果
     */
    @GetMapping("/details")
    public ResponseEntity<Health> healthDetails() {
        return ResponseEntity.ok(healthIndicator.health());
    }

    /**
     * 简单的健康检查（用于快速检测服务是否运行）
     * @return 健康状态
     */
    @GetMapping("/ping")
    public ResponseEntity<String> ping() {
        return ResponseEntity.ok("pong");
    }
}