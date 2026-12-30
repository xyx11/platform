package com.micro.platform.system.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.Status;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 自定义健康检查指示器
 */
@Component
public class CustomHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {
        Map<String, Object> details = new HashMap<>();

        // 检查数据库连接
        boolean dbHealthy = checkDatabase();
        details.put("database", dbHealthy ? "healthy" : "unhealthy");

        // 检查Redis连接
        boolean redisHealthy = checkRedis();
        details.put("redis", redisHealthy ? "healthy" : "unhealthy");

        // 检查流程引擎
        boolean flowableHealthy = checkFlowable();
        details.put("flowable", flowableHealthy ? "healthy" : "unhealthy");

        // 检查系统资源
        checkSystemResources(details);

        // 根据检查结果设置整体健康状态
        Status status = (dbHealthy && redisHealthy && flowableHealthy) ? Status.UP : Status.DOWN;

        return Health.status(status)
                .withDetails(details)
                .build();
    }

    private boolean checkDatabase() {
        // 这里应该实现数据库连接检查逻辑
        // 为演示目的，返回true
        return true;
    }

    private boolean checkRedis() {
        // 这里应该实现Redis连接检查逻辑
        // 为演示目的，返回true
        return true;
    }

    private boolean checkFlowable() {
        // 这里应该实现Flowable引擎检查逻辑
        // 为演示目的，返回true
        return true;
    }

    private void checkSystemResources(Map<String, Object> details) {
        // 检查系统资源使用情况
        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;

        details.put("memory.max", formatBytes(maxMemory));
        details.put("memory.total", formatBytes(totalMemory));
        details.put("memory.free", formatBytes(freeMemory));
        details.put("memory.used", formatBytes(usedMemory));

        // 检查CPU使用率（简单估算）
        int processors = runtime.availableProcessors();
        details.put("cpu.processors", processors);
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1048576) return bytes / 1024 + " KB";
        if (bytes < 1073741824) return bytes / 1048576 + " MB";
        return bytes / 1073741824 + " GB";
    }
}