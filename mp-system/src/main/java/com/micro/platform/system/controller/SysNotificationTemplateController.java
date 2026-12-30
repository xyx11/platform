package com.micro.platform.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.result.PageResult;
import com.micro.platform.common.core.result.Result;
import com.micro.platform.common.log.annotation.OperationLog;
import com.micro.platform.common.log.annotation.OperationType;
import com.micro.platform.system.entity.SysNotificationTemplate;
import com.micro.platform.system.service.SysNotificationTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

/**
 * 通知模板管理（管理员）
 */
@RestController
@RequestMapping("/system/notification/template")
@Tag(name = "通知模板管理")
public class SysNotificationTemplateController {

    private final SysNotificationTemplateService templateService;

    public SysNotificationTemplateController(SysNotificationTemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping("/list")
    @Operation(summary = "查询通知模板")
    @SaCheckPermission("system:notification:template:list")
    @OperationLog(module = "通知模板", type = OperationType.QUERY)
    public Result<PageResult<SysNotificationTemplate>> list(SysNotificationTemplate query,
                                                            @RequestParam(defaultValue = "1") Integer pageNum,
                                                            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<SysNotificationTemplate> page = templateService.selectTemplatePage(query, pageNum, pageSize);
        return Result.success(PageResult.build(page));
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取通知模板")
    @SaCheckPermission("system:notification:template:list")
    public Result<SysNotificationTemplate> get(@PathVariable Long id) {
        return Result.success(templateService.getById(id));
    }

    @PostMapping
    @Operation(summary = "新增通知模板")
    @SaCheckPermission("system:notification:template:add")
    @OperationLog(module = "通知模板", type = OperationType.INSERT)
    public Result<SysNotificationTemplate> add(@RequestBody SysNotificationTemplate template) {
        return Result.success(templateService.createTemplate(template));
    }

    @PutMapping
    @Operation(summary = "修改通知模板")
    @SaCheckPermission("system:notification:template:edit")
    @OperationLog(module = "通知模板", type = OperationType.UPDATE)
    public Result<SysNotificationTemplate> update(@RequestBody SysNotificationTemplate template) {
        return Result.success(templateService.updateTemplate(template));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除通知模板")
    @SaCheckPermission("system:notification:template:remove")
    @OperationLog(module = "通知模板", type = OperationType.DELETE)
    public Result<Void> delete(@PathVariable Long id) {
        templateService.deleteTemplate(id);
        return Result.success();
    }
}
