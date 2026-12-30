package com.micro.platform.system.controller;

import com.micro.platform.common.core.controller.BaseController;
import com.micro.platform.common.core.page.TableDataInfo;
import com.micro.platform.common.core.result.R;
import com.micro.platform.system.dto.TestDataPermissionRuleRequest;
import com.micro.platform.system.dto.TestDataPermissionRuleResponse;
import com.micro.platform.system.entity.SysDataPermissionRule;
import com.micro.platform.system.service.SysDataPermissionRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据权限规则控制器
 */
@RestController
@RequestMapping("/system/data-permission-rule")
public class DataPermissionRuleController extends BaseController {

    @Autowired
    private SysDataPermissionRuleService dataPermissionRuleService;

    /**
     * 查询数据权限规则列表
     */
    @PreAuthorize("@ss.hasPermi('system:data-permission:rule:list')")
    @GetMapping("/page")
    public TableDataInfo list(SysDataPermissionRule rule) {
        startPage();
        List<SysDataPermissionRule> list = dataPermissionRuleService.selectDataPermissionRuleList(rule);
        return getDataTable(list);
    }

    /**
     * 获取数据权限规则详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:data-permission:rule:query')")
    @GetMapping("/{id}")
    public R<SysDataPermissionRule> getInfo(@PathVariable Long id) {
        return R.success(dataPermissionRuleService.selectDataPermissionRuleById(id));
    }

    /**
     * 新增数据权限规则
     */
    @PreAuthorize("@ss.hasPermi('system:data-permission:rule:add')")
    @PostMapping
    public R<Void> add(@RequestBody SysDataPermissionRule rule) {
        dataPermissionRuleService.insertDataPermissionRule(rule);
        return R.success();
    }

    /**
     * 修改数据权限规则
     */
    @PreAuthorize("@ss.hasPermi('system:data-permission:rule:edit')")
    @PutMapping
    public R<Void> edit(@RequestBody SysDataPermissionRule rule) {
        dataPermissionRuleService.updateDataPermissionRule(rule);
        return R.success();
    }

    /**
     * 删除数据权限规则
     */
    @PreAuthorize("@ss.hasPermi('system:data-permission:rule:remove')")
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        dataPermissionRuleService.deleteDataPermissionRuleByIds(ids);
        return R.success();
    }

    /**
     * 测试规则
     */
    @PreAuthorize("@ss.hasPermi('system:data-permission:rule:test')")
    @PostMapping("/test")
    public R<TestDataPermissionRuleResponse> testRule(@RequestBody TestDataPermissionRuleRequest request) {
        TestDataPermissionRuleResponse response = dataPermissionRuleService.testRule(
            request.getExpression(), request.getContextVariables());
        return R.success(response);
    }

    /**
     * 验证表达式
     */
    @PreAuthorize("@ss.hasPermi('system:data-permission:rule:test')")
    @PostMapping("/validate-expression")
    public R<?> validateExpression(@RequestBody TestDataPermissionRuleRequest request) {
        return R.success(dataPermissionRuleService.validateExpression(
            request.getExpression(), request.getContextVariables()));
    }
}