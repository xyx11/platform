package com.micro.platform.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.service.impl.ServiceImplX;
import com.micro.platform.system.entity.SysNotificationOutbox;
import com.micro.platform.system.mapper.SysNotificationOutboxMapper;
import com.micro.platform.system.notification.EmailSender;
import com.micro.platform.system.service.NotificationOutboxService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationOutboxServiceImpl
        extends ServiceImplX<SysNotificationOutboxMapper, SysNotificationOutbox>
        implements NotificationOutboxService {

    private static final Logger log = LoggerFactory.getLogger(NotificationOutboxServiceImpl.class);
    private static final int MAX_ERROR_LENGTH = 500;
    private static final long[] BACKOFF_MINUTES = {1, 5, 15, 60, 240};

    private final ObjectProvider<EmailSender> emailSenderProvider;

    @Value("${notification.email.max-retry:3}")
    private int defaultMaxRetry;

    @Value("${notification.email.stale-sending-minutes:10}")
    private int staleSendingMinutes;

    public NotificationOutboxServiceImpl(ObjectProvider<EmailSender> emailSenderProvider) {
        this.emailSenderProvider = emailSenderProvider;
    }

    @Override
    public Page<SysNotificationOutbox> selectOutboxPage(SysNotificationOutbox query,
                                                        Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<SysNotificationOutbox> wrapper = new LambdaQueryWrapper<>();
        if (query != null) {
            wrapper.like(StringUtils.hasText(query.getRecipient()),
                            SysNotificationOutbox::getRecipient, query.getRecipient())
                    .eq(StringUtils.hasText(query.getStatus()),
                            SysNotificationOutbox::getStatus, query.getStatus())
                    .eq(StringUtils.hasText(query.getChannel()),
                            SysNotificationOutbox::getChannel, query.getChannel())
                    .eq(StringUtils.hasText(query.getTemplateCode()),
                            SysNotificationOutbox::getTemplateCode, query.getTemplateCode());
        }
        wrapper.orderByDesc(SysNotificationOutbox::getCreateTime);
        return baseMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public void enqueueEmail(String templateCode, String recipient, String subject, String html,
                             String bizType, String bizId) {
        if (!StringUtils.hasText(recipient)) {
            return;
        }
        SysNotificationOutbox outbox = new SysNotificationOutbox();
        outbox.setChannel("EMAIL");
        outbox.setTemplateCode(templateCode);
        outbox.setRecipient(recipient.trim());
        outbox.setSubject(truncate(subject, 255));
        outbox.setContent(html);
        outbox.setStatus(SysNotificationOutbox.STATUS_PENDING);
        outbox.setRetryCount(0);
        outbox.setMaxRetry(Math.max(1, defaultMaxRetry));
        outbox.setNextRetryTime(LocalDateTime.now().minusMinutes(1));
        outbox.setBizType(bizType);
        outbox.setBizId(bizId);
        outbox.setCreateTime(LocalDateTime.now());
        outbox.setUpdateTime(LocalDateTime.now());
        save(outbox);
    }

    @Override
    public int dispatchPending(int limit) {
        int batchSize = Math.max(1, Math.min(limit, 200));
        LocalDateTime now = LocalDateTime.now();
        int reclaimed = baseMapper.reclaimStale(now.minusMinutes(staleSendingMinutes), now);
        if (reclaimed > 0) {
            log.warn("重新认领 {} 条超时 SENDING 出箱记录", reclaimed);
        }

        List<SysNotificationOutbox> rows = baseMapper.selectDispatchable(batchSize, now);
        int sent = 0;
        for (SysNotificationOutbox row : rows) {
            if (baseMapper.claim(row.getId(), now) == 0) {
                continue;
            }
            SysNotificationOutbox claimed = getById(row.getId());
            if (claimed == null) {
                continue;
            }
            try {
                EmailSender sender = emailSenderProvider.getIfAvailable();
                if (sender == null) {
                    throw new IllegalStateException("邮件发送器未配置（检查 spring.mail.host）");
                }
                sender.sendHtml(claimed.getRecipient(), claimed.getSubject(), claimed.getContent());
                markSent(claimed.getId());
                sent++;
            } catch (Exception e) {
                markFailed(claimed, e);
            }
        }
        return sent;
    }

    @Override
    public boolean retry(Long id) {
        SysNotificationOutbox outbox = getById(id);
        if (outbox == null) {
            throw new BusinessException(404, "出箱记录不存在");
        }
        if (SysNotificationOutbox.STATUS_SENT.equals(outbox.getStatus())) {
            throw new BusinessException(400, "该邮件已发送成功，无需重试");
        }
        return update(new LambdaUpdateWrapper<SysNotificationOutbox>()
                .eq(SysNotificationOutbox::getId, id)
                .set(SysNotificationOutbox::getStatus, SysNotificationOutbox.STATUS_PENDING)
                .set(SysNotificationOutbox::getRetryCount, 0)
                .set(SysNotificationOutbox::getNextRetryTime, LocalDateTime.now().minusMinutes(1))
                .set(SysNotificationOutbox::getLastError, null)
                .set(SysNotificationOutbox::getUpdateTime, LocalDateTime.now()));
    }

    private void markSent(Long id) {
        update(new LambdaUpdateWrapper<SysNotificationOutbox>()
                .eq(SysNotificationOutbox::getId, id)
                .set(SysNotificationOutbox::getStatus, SysNotificationOutbox.STATUS_SENT)
                .set(SysNotificationOutbox::getLastError, null)
                .set(SysNotificationOutbox::getNextRetryTime, null)
                .set(SysNotificationOutbox::getUpdateTime, LocalDateTime.now()));
    }

    private void markFailed(SysNotificationOutbox row, Exception error) {
        int retryCount = (row.getRetryCount() == null ? 0 : row.getRetryCount()) + 1;
        int maxRetry = row.getMaxRetry() == null ? Math.max(1, defaultMaxRetry) : row.getMaxRetry();
        LambdaUpdateWrapper<SysNotificationOutbox> update = new LambdaUpdateWrapper<SysNotificationOutbox>()
                .eq(SysNotificationOutbox::getId, row.getId())
                .set(SysNotificationOutbox::getRetryCount, retryCount)
                .set(SysNotificationOutbox::getLastError,
                        truncate(error.getClass().getSimpleName() + ": " + error.getMessage(), MAX_ERROR_LENGTH))
                .set(SysNotificationOutbox::getUpdateTime, LocalDateTime.now());
        if (retryCount >= maxRetry) {
            update.set(SysNotificationOutbox::getStatus, SysNotificationOutbox.STATUS_FAILED)
                    .set(SysNotificationOutbox::getNextRetryTime, null);
            log.error("邮件出箱 {} 达到最大重试次数 {}，标记 FAILED：{}",
                    row.getId(), maxRetry, error.getMessage());
        } else {
            update.set(SysNotificationOutbox::getStatus, SysNotificationOutbox.STATUS_PENDING)
                    .set(SysNotificationOutbox::getNextRetryTime,
                            LocalDateTime.now().plusMinutes(backoffMinutes(retryCount)));
            log.warn("邮件出箱 {} 第 {} 次发送失败，稍后重试：{}",
                    row.getId(), retryCount, error.getMessage());
        }
        update(update);
    }

    private long backoffMinutes(int retryCount) {
        int index = Math.min(Math.max(retryCount - 1, 0), BACKOFF_MINUTES.length - 1);
        return BACKOFF_MINUTES[index];
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
