package com.micro.platform.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.result.PageResult;
import com.micro.platform.common.core.result.Result;
import com.micro.platform.common.log.annotation.OperationLog;
import com.micro.platform.common.log.annotation.OperationType;
import com.micro.platform.system.entity.SysDataPermissionRule;
import com.micro.platform.system.service.SysDataPermissionRuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 数据权限规则 Controller
 */
@RestController
@RequestMapping("/system/data-permission/rule")
@Tag(name = "细粒度数据权限规则管理")
public class SysDataPermissionRuleController {

    private final SysDataPermissionRuleService ruleService;

    public SysDataPermissionRuleController(SysDataPermissionRuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping("/list")
    @Operation(summary = "查询数据权限规则列表")
    @PreAuthorize("@ss.hasPermission('system:data-permission:rule:list')")
    @OperationLog(module = "细粒度数据权限规则", type = OperationType.QUERY)
    public Result<PageResult<SysDataPermissionRule>> list(SysDataPermissionRule rule,
                                                          @RequestParam(defaultValue = "1") Integer pageNum,
                                                          @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<SysDataPermissionRule> page = ruleService.selectRulePage(rule, pageNum, pageSize);
        PageResult<SysDataPermissionRule> result = PageResult.build(page);
        return Result.success(result);
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取数据权限规则详情")
    @PreAuthorize("@ss.hasPermission('system:data-permission:rule:query')")
    @OperationLog(module = "细粒度数据权限规则", type = OperationType.QUERY)
    public Result<SysDataPermissionRule> get(@PathVariable Long id) {
        SysDataPermissionRule rule = ruleService.getById(id);
        return Result.success(rule);
    }

    @GetMapping("/role/{roleId}")
    @Operation(summary = "获取角色的数据权限规则")
    @PreAuthorize("@ss.hasPermission('system:data-permission:rule:query')")
    @OperationLog(module = "细粒度数据权限规则", type = OperationType.QUERY)
    public Result<List<SysDataPermissionRule>> getByRole(@PathVariable Long roleId) {
        List<SysDataPermissionRule> rules = ruleService.selectByRoleId(roleId);
        return Result.success(rules);
    }

    @PostMapping
    @Operation(summary = "创建数据权限规则")
    @PreAuthorize("@ss.hasPermission('system:data-permission:rule:add')")
    @OperationLog(module = "细粒度数据权限规则", type = OperationType.INSERT)
    public Result<Void> create(@RequestBody SysDataPermissionRule rule) {
        ruleService.createRule(rule);
        return Result.success();
    }

    @PutMapping
    @Operation(summary = "更新数据权限规则")
    @PreAuthorize("@ss.hasPermission('system:data-permission:rule:edit')")
    @OperationLog(module = "细粒度数据权限规则", type = OperationType.UPDATE)
    public Result<Void> update(@RequestBody SysDataPermissionRule rule) {
        ruleService.updateRule(rule);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除数据权限规则")
    @PreAuthorize("@ss.hasPermission('system:data-permission:rule:remove')")
    @OperationLog(module = "细粒度数据权限规则", type = OperationType.DELETE)
    public Result<Void> delete(@PathVariable Long id) {
        ruleService.deleteRule(id);
        return Result.success();
    }

    @PostMapping("/test")
    @Operation(summary = "测试数据权限规则")
    @PreAuthorize("@ss.hasPermission('system:data-permission:rule:test')")
    @OperationLog(module = "细粒度数据权限规则", type = OperationType.QUERY)
    public Result<TestDataPermissionRuleResponse> test(@RequestBody TestDataPermissionRuleRequest request) {
        TestDataPermissionRuleResponse result = ruleService.testRule(request.getExpression(), request.getContextVariables());
        return Result.success(result);
    }

    @PostMapping("/validate-expression")
    @Operation(summary = "验证SpEL表达式")
    @PreAuthorize("@ss.hasPermission('system:data-permission:rule:test')")
    @OperationLog(module = "细粒度数据权限规则", type = OperationType.QUERY)
    public Result<ExpressionValidationResponse> validateExpression(@RequestBody ExpressionValidationRequest request) {
        ExpressionValidationResponse result = ruleService.validateExpression(request.getExpression(), request.getContextVariables());
        return Result.success(result);
    }
}