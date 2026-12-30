package com.micro.platform.system.workorder.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.result.Result;
import com.micro.platform.common.log.annotation.OperationLog;
import com.micro.platform.common.log.annotation.OperationType;
import com.micro.platform.system.workorder.entity.MaintWorkOrder;
import com.micro.platform.system.workorder.service.MaintWorkOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 设备维修工单控制器（v1 垂直流程样板）。
 */
@Tag(name = "维修工单", description = "设备维修工单")
@RestController
@RequestMapping("/system/workorder")
public class MaintWorkOrderController {

    private final MaintWorkOrderService workOrderService;

    public MaintWorkOrderController(MaintWorkOrderService workOrderService) {
        this.workOrderService = workOrderService;
    }

    @Operation(summary = "工单列表")
    @SaCheckPermission("workorder:query")
    @GetMapping("/list")
    public Result<Page<MaintWorkOrder>> list(MaintWorkOrder query,
                                             @RequestParam(defaultValue = "1") Integer pageNum,
                                             @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(workOrderService.selectWorkOrderPage(query, pageNum, pageSize));
    }

    @Operation(summary = "工单统计")
    @SaCheckPermission("workorder:query")
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        return Result.success(workOrderService.stats());
    }

    @Operation(summary = "可派工人员")
    @SaCheckPermission("workorder:assign")
    @GetMapping("/assignees")
    public Result<java.util.List<java.util.Map<String, Object>>> assignees() {
        return Result.success(workOrderService.listAssignees());
    }

    @Operation(summary = "工单详情")
    @SaCheckPermission("workorder:query")
    @GetMapping("/{id}")
    public Result<MaintWorkOrder> get(@PathVariable Long id) {
        return Result.success(workOrderService.getVisibleWorkOrder(id));
    }

    @Operation(summary = "报修")
    @SaCheckPermission("workorder:add")
    @OperationLog(module = "维修工单", type = OperationType.INSERT, description = "报修")
    @PostMapping
    public Result<MaintWorkOrder> add(@RequestBody MaintWorkOrder order) {
        return Result.success(workOrderService.createWorkOrder(order));
    }

    @Operation(summary = "派工")
    @SaCheckPermission("workorder:assign")
    @OperationLog(module = "维修工单", type = OperationType.UPDATE, description = "派工")
    @PutMapping("/{id}/assign")
    public Result<Void> assign(@PathVariable Long id, @RequestParam Long assigneeId) {
        workOrderService.assign(id, assigneeId);
        return Result.success();
    }

    @Operation(summary = "开始维修")
    @SaCheckPermission("workorder:start")
    @OperationLog(module = "维修工单", type = OperationType.UPDATE, description = "开始维修")
    @PutMapping("/{id}/start")
    public Result<Void> start(@PathVariable Long id) {
        workOrderService.start(id);
        return Result.success();
    }

    @Operation(summary = "提交验收")
    @SaCheckPermission("workorder:submit")
    @OperationLog(module = "维修工单", type = OperationType.UPDATE, description = "提交验收")
    @PutMapping("/{id}/submit")
    public Result<Void> submit(@PathVariable Long id) {
        workOrderService.submit(id);
        return Result.success();
    }

    @Operation(summary = "验收完成")
    @SaCheckPermission("workorder:accept")
    @OperationLog(module = "维修工单", type = OperationType.UPDATE, description = "验收完成")
    @PutMapping("/{id}/accept")
    public Result<Void> accept(@PathVariable Long id) {
        workOrderService.accept(id);
        return Result.success();
    }

    @Operation(summary = "取消工单")
    @SaCheckPermission("workorder:cancel")
    @OperationLog(module = "维修工单", type = OperationType.UPDATE, description = "取消工单")
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        workOrderService.cancel(id);
        return Result.success();
    }
}
