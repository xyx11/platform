package com.micro.platform.system.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * 性能监控配置
 */
@Configuration
@EnableAspectJAutoProxy
@ComponentScan(basePackages = "com.micro.platform.system.aspect")
public class PerformanceMonitorConfig {
}