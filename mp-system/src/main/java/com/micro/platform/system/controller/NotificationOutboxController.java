package com.micro.platform.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.result.PageResult;
import com.micro.platform.common.core.result.Result;
import com.micro.platform.common.log.annotation.OperationLog;
import com.micro.platform.common.log.annotation.OperationType;
import com.micro.platform.system.entity.SysNotificationOutbox;
import com.micro.platform.system.service.NotificationOutboxService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

/**
 * 邮件出箱管理（管理员）
 */
@RestController
@RequestMapping("/system/notification/outbox")
@Tag(name = "通知出箱管理")
public class NotificationOutboxController {

    private final NotificationOutboxService outboxService;

    @Value("${notification.email.enabled:false}")
    private boolean emailEnabled;

    public NotificationOutboxController(NotificationOutboxService outboxService) {
        this.outboxService = outboxService;
    }

    @GetMapping("/list")
    @Operation(summary = "查询邮件出箱")
    @SaCheckPermission("system:notification:outbox:list")
    @OperationLog(module = "邮件队列", type = OperationType.QUERY)
    public Result<PageResult<SysNotificationOutbox>> list(SysNotificationOutbox query,
                                                          @RequestParam(defaultValue = "1") Integer pageNum,
                                                          @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<SysNotificationOutbox> page = outboxService.selectOutboxPage(query, pageNum, pageSize);
        return Result.success(PageResult.build(page));
    }

    @PostMapping("/{id}/retry")
    @Operation(summary = "重试单条邮件")
    @SaCheckPermission("system:notification:outbox:retry")
    @OperationLog(module = "邮件队列", type = OperationType.UPDATE)
    public Result<Void> retry(@PathVariable Long id) {
        requireEmailEnabled();
        outboxService.retry(id);
        return Result.success();
    }

    @PostMapping("/dispatch")
    @Operation(summary = "立即调度一批邮件")
    @SaCheckPermission("system:notification:outbox:retry")
    @OperationLog(module = "邮件队列", type = OperationType.UPDATE)
    public Result<Integer> dispatch(@RequestParam(defaultValue = "20") Integer limit) {
        requireEmailEnabled();
        return Result.success(outboxService.dispatchPending(limit));
    }

    private void requireEmailEnabled() {
        if (!emailEnabled) {
            throw new BusinessException(400, "邮件通知未启用，请配置 SMTP 并设置 notification.email.enabled=true");
        }
    }
}
