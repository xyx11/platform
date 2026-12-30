package com.micro.platform.system.health;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis健康检查指示器
 */
@Component
public class RedisHealthIndicator implements HealthIndicator {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public Health health() {
        try {
            String ping = redisTemplate.getConnectionFactory().getConnection().ping();
            if ("PONG".equals(ping)) {
                return Health.up()
                        .withDetail("redis", "Redis is available")
                        .withDetail("connection", "Connected successfully")
                        .build();
            } else {
                return Health.down()
                        .withDetail("redis", "Redis ping failed")
                        .build();
            }
        } catch (Exception e) {
            return Health.down()
                    .withDetail("redis", "Redis connection failed")
                    .withException(e)
                    .build();
        }
    }
}