package com.micro.platform.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.service.IServiceX;
import com.micro.platform.system.entity.SysNotificationOutbox;

/**
 * 通知出箱服务：外部渠道落库后由调度器认领、发送、失败退避重试。
 */
public interface NotificationOutboxService extends IServiceX<SysNotificationOutbox> {

    Page<SysNotificationOutbox> selectOutboxPage(SysNotificationOutbox query, Integer pageNum, Integer pageSize);

    void enqueueEmail(String templateCode, String recipient, String subject, String html,
                      String bizType, String bizId);

    /**
     * 认领并发送一批到期记录，返回成功发送数量。
     */
    int dispatchPending(int limit);

    /**
     * 人工重试：把 FAILED/PENDING 记录重置为立即可发送。
     *
     * @return 是否找到并重置
     */
    boolean retry(Long id);
}
