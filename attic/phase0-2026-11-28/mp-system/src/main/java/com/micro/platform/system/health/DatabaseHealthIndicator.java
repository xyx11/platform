package com.micro.platform.system.health;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 数据库健康检查指示器
 */
@Component
public class DatabaseHealthIndicator implements HealthIndicator {

    @Autowired
    private DataSource dataSource;

    @Override
    public Health health() {
        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(5)) {
                return Health.up()
                        .withDetail("database", "Database is available")
                        .withDetail("connection", "Connected successfully")
                        .build();
            } else {
                return Health.down()
                        .withDetail("database", "Database is not valid")
                        .build();
            }
        } catch (SQLException e) {
            return Health.down()
                    .withDetail("database", "Database connection failed")
                    .withException(e)
                    .build();
        }
    }
}