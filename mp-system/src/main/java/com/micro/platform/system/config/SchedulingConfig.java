package com.micro.platform.system.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 消息清理与邮件出箱重试依赖 Spring 调度。
 *
 * <p>启用调度后，仍由各任务自己的 {@code @ConditionalOnProperty} 控制是否真正注册。</p>
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
