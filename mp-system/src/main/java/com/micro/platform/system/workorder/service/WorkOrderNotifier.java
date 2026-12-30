package com.micro.platform.system.workorder.service;

import com.micro.platform.system.entity.SysMessage;
import com.micro.platform.system.entity.SysNotificationTemplate;
import com.micro.platform.system.entity.SysUser;
import com.micro.platform.system.mapper.SysUserMapper;
import com.micro.platform.system.notification.NotificationTemplateRenderer;
import com.micro.platform.system.service.NotificationOutboxService;
import com.micro.platform.system.service.SysMessageService;
import com.micro.platform.system.service.SysNotificationTemplateService;
import com.micro.platform.system.service.WebSocketNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 工单通知出口：模板渲染 -> 站内信 + WebSocket -> 邮件出箱。
 *
 * <p>所有异常都被吞掉，通知失败不能影响工单状态事务。</p>
 */
@Component
public class WorkOrderNotifier {

    private static final Logger log = LoggerFactory.getLogger(WorkOrderNotifier.class);
    private static final String BIZ_TYPE = "WORKORDER";

    private final SysNotificationTemplateService templateService;
    private final NotificationTemplateRenderer renderer;
    private final SysMessageService messageService;
    private final WebSocketNotificationService webSocketNotificationService;
    private final NotificationOutboxService outboxService;
    private final SysUserMapper userMapper;

    @Value("${notification.email.enabled:false}")
    private boolean emailEnabled;

    @Value("${notification.message.retention-days:90}")
    private int retentionDays;

    public WorkOrderNotifier(SysNotificationTemplateService templateService,
                             NotificationTemplateRenderer renderer,
                             SysMessageService messageService,
                             WebSocketNotificationService webSocketNotificationService,
                             NotificationOutboxService outboxService,
                             SysUserMapper userMapper) {
        this.templateService = templateService;
        this.renderer = renderer;
        this.messageService = messageService;
        this.webSocketNotificationService = webSocketNotificationService;
        this.outboxService = outboxService;
        this.userMapper = userMapper;
    }

    public void notify(Long userId, String templateCode, Map<String, Object> variables) {
        if (userId == null) {
            return;
        }
        SysNotificationTemplate template = loadTemplate(templateCode);
        String title = renderTitle(template, templateCode, variables);
        String content = renderContent(template, variables);

        pushWebSocket(userId, title, content);
        persistMessage(userId, title, content);
        enqueueEmail(userId, template, templateCode, title, content, variables);
    }

    private SysNotificationTemplate loadTemplate(String templateCode) {
        try {
            return templateService.findEnabled(templateCode);
        } catch (Exception e) {
            log.warn("加载通知模板失败，使用兜底文案：{}", templateCode, e);
            return null;
        }
    }

    private String renderTitle(SysNotificationTemplate template, String templateCode,
                               Map<String, Object> variables) {
        if (template != null) {
            return renderer.render(template.getTitleTemplate(), variables, false);
        }
        return switch (templateCode) {
            case "WORKORDER_ASSIGN" -> "新维修工单";
            case "WORKORDER_SUBMIT" -> "工单待验收";
            case "WORKORDER_ACCEPT" -> "工单已验收";
            default -> "工单通知";
        };
    }

    private String renderContent(SysNotificationTemplate template, Map<String, Object> variables) {
        if (template != null) {
            return renderer.render(template.getContentTemplate(), variables, false);
        }
        return "工单 " + String.valueOf(variables.getOrDefault("orderNo", "")) + " 状态已更新，请登录系统查看。";
    }

    private void pushWebSocket(Long userId, String title, String content) {
        try {
            webSocketNotificationService.sendTodoNotification(userId, title, content, "WORKORDER");
        } catch (Exception e) {
            log.warn("工单 WebSocket 通知失败：userId={}", userId, e);
        }
    }

    private void persistMessage(Long userId, String title, String content) {
        try {
            SysMessage message = new SysMessage();
            message.setMessageType(3);
            message.setLevel(1);
            message.setReceiverId(userId);
            message.setTitle(title);
            message.setContent(content);
            message.setExpireTime(retentionDays > 0
                    ? LocalDateTime.now().plusDays(retentionDays) : null);
            messageService.sendMessage(message);
        } catch (Exception e) {
            log.warn("工单站内信持久化失败：userId={}", userId, e);
        }
    }

    private void enqueueEmail(Long userId, SysNotificationTemplate template, String templateCode,
                              String title, String content, Map<String, Object> variables) {
        if (!emailEnabled || (template != null && !template.supports("EMAIL"))) {
            return;
        }
        try {
            SysUser user = userMapper.selectById(userId);
            if (user == null || !StringUtils.hasText(user.getEmail())) {
                return;
            }
            String escapedTitle = HtmlUtils.htmlEscape(title);
            String escapedContent = HtmlUtils.htmlEscape(content);
            String html = "<div style=\"font-family:Arial,'Microsoft YaHei',sans-serif;line-height:1.6;color:#333\">"
                    + "<h2 style=\"margin:0 0 12px\">" + escapedTitle + "</h2>"
                    + "<p style=\"margin:0 0 16px\">" + escapedContent.replace("\n", "<br/>") + "</p>"
                    + "<p style=\"color:#909399;font-size:12px\">此邮件由系统自动发送，请勿回复。</p>"
                    + "</div>";
            outboxService.enqueueEmail(templateCode, user.getEmail(), title, html, BIZ_TYPE,
                    String.valueOf(variables.getOrDefault("workOrderId", "")));
        } catch (Exception e) {
            log.warn("工单邮件入队失败：userId={}", userId, e);
        }
    }
}
