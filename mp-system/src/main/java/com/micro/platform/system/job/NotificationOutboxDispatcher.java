package com.micro.platform.system.job;

import com.micro.platform.system.service.NotificationOutboxService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 邮件出箱调度器。仅在显式启用邮件时运行，避免占位 SMTP 配置触发真实连接。
 */
@Component
@ConditionalOnProperty(name = "notification.email.enabled", havingValue = "true")
public class NotificationOutboxDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationOutboxDispatcher.class);

    private final NotificationOutboxService outboxService;

    @Value("${notification.email.batch-size:20}")
    private int batchSize;

    public NotificationOutboxDispatcher(NotificationOutboxService outboxService) {
        this.outboxService = outboxService;
    }

    @Scheduled(
            initialDelayString = "${notification.email.dispatch-initial-delay-ms:30000}",
            fixedDelayString = "${notification.email.dispatch-interval-ms:60000}")
    public void dispatch() {
        try {
            int sent = outboxService.dispatchPending(batchSize);
            if (sent > 0) {
                log.info("邮件出箱本轮发送成功 {} 条", sent);
            }
        } catch (Exception e) {
            log.error("邮件出箱调度失败", e);
        }
    }
}
