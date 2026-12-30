package com.micro.platform.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.service.IServiceX;
import com.micro.platform.system.dto.DataPermissionRuleDTO;
import com.micro.platform.system.entity.SysDataPermissionRule;

import java.util.List;

/**
 * 数据权限规则服务接口
 */
public interface SysDataPermissionRuleService extends IServiceX<SysDataPermissionRule> {

    /**
     * 分页查询权限规则
     *
     * @param page         分页对象
     * @param ruleDTO      查询条件
     * @return 分页结果
     */
    Page<SysDataPermissionRule> selectPage(Page<SysDataPermissionRule> page, DataPermissionRuleDTO ruleDTO);

    /**
     * 根据角色ID获取权限规则列表
     *
     * @param roleId 角色ID
     * @return 权限规则列表
     */
    List<SysDataPermissionRule> selectByRoleId(Long roleId);

    /**
     * 根据菜单ID获取权限规则列表
     *
     * @param menuId 菜单ID
     * @return 权限规则列表
     */
    List<SysDataPermissionRule> selectByMenuId(Long menuId);

    /**
     * 获取角色的完整权限配置（包括流程）
     *
     * @param roleId 角色ID
     * @return 权限配置信息
     */
    DataPermissionRuleDTO getRolePermissionConfig(Long roleId);

    /**
     * 验证规则表达式
     *
     * @param expression 表达式
     * @param contextVariables 上下文变量
     * @return 验证结果
     */
    TestDataPermissionRuleResponse validateExpression(String expression, Object contextVariables);
}