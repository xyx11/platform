package com.micro.platform.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.service.IDataScopeService;
import com.micro.platform.common.core.result.Result;
import com.micro.platform.common.log.annotation.OperationLog;
import com.micro.platform.common.log.annotation.OperationType;
import com.micro.platform.system.entity.SysDataPermissionRule;
import com.micro.platform.system.service.SysDataPermissionRuleService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据权限规则控制器
 */
@RestController
@RequestMapping("/system/data-permission")
@SaCheckPermission("system:data-permission:query")
public class DataPermissionController {

    @Autowired
    private SysDataPermissionRuleService dataPermissionRuleService;

    @Autowired
    private IDataScopeService dataScopeService;

    /**
     * 根据角色和菜单获取数据权限规则
     * @param roleId 角色ID
     * @param menuId 菜单ID
     * @return 权限规则列表
     */
    @GetMapping("/rules/{roleId}/{menuId}")
    public List<SysDataPermissionRule> getDataPermissionRules(
            @PathVariable Long roleId,
            @PathVariable Long menuId) {
        return dataPermissionRuleService.getRulesByRoleAndMenu(roleId, menuId);
    }

    /**
     * 查询指定角色、菜单的数据权限规则（管理接口）。
     *
     * <p>该接口返回规则配置，不会执行数据过滤；实际行级过滤由带
     * {@code @DataScope} 的业务查询方法触发。</p>
     * @param roleId 角色ID
     * @param menuId 菜单ID
     * @return 权限规则列表
     */
    @GetMapping("/apply/{roleId}/{menuId}")
    public List<SysDataPermissionRule> applyDataScope(
            @PathVariable Long roleId,
            @PathVariable Long menuId) {
        return dataPermissionRuleService.getRulesByRoleAndMenu(roleId, menuId);
    }

    /**
     * 测试 SpEL 表达式评估
     * @param expression SpEL 表达式
     * @param context 上下文数据
     * @return 评估结果
     */
    @PostMapping("/evaluate")
    public boolean evaluateExpression(
            @RequestParam String expression,
            @RequestBody java.util.Map<String, Object> context) {
        return dataScopeService.evaluateSpelExpression(expression, context);
    }

    /**
     * 分页查询规则配置。与只返回启用规则的运行期查询不同，管理列表同时返回停用规则。
     */
    @Operation(summary = "分页查询数据权限规则")
    @GetMapping("/rules/page")
    public Result<Page<SysDataPermissionRule>> rulePage(
            @RequestParam(required = false) Long roleId,
            @RequestParam(required = false) Long menuId,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) Integer permissionType,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(dataPermissionRuleService.selectRulePage(
                roleId, menuId, tableName, permissionType, status, pageNum, pageSize));
    }

    @Operation(summary = "新增数据权限规则")
    @OperationLog(module = "数据权限", type = OperationType.INSERT, description = "新增数据权限规则")
    @SaCheckPermission("system:data-permission:add")
    @PostMapping("/rules")
    public Result<Long> addRule(@RequestBody SysDataPermissionRule rule) {
        return Result.success(dataPermissionRuleService.createRule(rule));
    }

    @Operation(summary = "修改数据权限规则")
    @OperationLog(module = "数据权限", type = OperationType.UPDATE, description = "修改数据权限规则")
    @SaCheckPermission("system:data-permission:edit")
    @PutMapping("/rules")
    public Result<Void> updateRule(@RequestBody SysDataPermissionRule rule) {
        dataPermissionRuleService.updateRule(rule);
        return Result.success();
    }

    @Operation(summary = "删除数据权限规则")
    @OperationLog(module = "数据权限", type = OperationType.DELETE, description = "删除数据权限规则")
    @SaCheckPermission("system:data-permission:remove")
    @DeleteMapping("/rules/{ruleId}")
    public Result<Void> deleteRule(@PathVariable Long ruleId) {
        dataPermissionRuleService.deleteRule(ruleId);
        return Result.success();
    }
}
