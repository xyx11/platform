package com.micro.platform.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.service.IServiceX;
import com.micro.platform.system.entity.SysNotificationTemplate;

/**
 * 通知模板服务
 */
public interface SysNotificationTemplateService extends IServiceX<SysNotificationTemplate> {

    Page<SysNotificationTemplate> selectTemplatePage(SysNotificationTemplate query, Integer pageNum, Integer pageSize);

    /**
     * 按编码查启用模板；不存在或已停用返回 null。
     */
    SysNotificationTemplate findEnabled(String templateCode);

    SysNotificationTemplate createTemplate(SysNotificationTemplate template);

    SysNotificationTemplate updateTemplate(SysNotificationTemplate template);

    void deleteTemplate(Long templateId);
}
