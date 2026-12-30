package com.micro.platform.system.job;

import com.micro.platform.system.service.SysMessageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 站内消息保留期清理：每天清理超过保留期或已过期的消息。
 */
@Component
@ConditionalOnProperty(name = "notification.message.cleanup-enabled", havingValue = "true", matchIfMissing = true)
public class MessageCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(MessageCleanupJob.class);

    private final SysMessageService messageService;

    @Value("${notification.message.retention-days:90}")
    private int retentionDays;

    public MessageCleanupJob(SysMessageService messageService) {
        this.messageService = messageService;
    }

    @Scheduled(cron = "${notification.message.cleanup-cron:0 30 3 * * ?}")
    public void cleanup() {
        try {
            int removed = messageService.cleanupMessages(retentionDays);
            if (removed > 0) {
                log.info("消息清理完成：保留 {} 天，逻辑删除 {} 条", retentionDays, removed);
            }
        } catch (Exception e) {
            log.error("消息清理任务失败", e);
        }
    }
}
