package com.micro.platform.system.plugin;

import com.micro.platform.system.entity.SysDataPermissionRule;
import com.micro.platform.system.service.SysDataPermissionRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 数据权限规则插件
 * 用于扩展和管理数据权限规则功能
 */
@Component
public class DataPermissionRulePlugin {

    @Autowired
    private SysDataPermissionRuleService ruleService;

    /**
     * 根据角色ID获取权限规则列表
     */
    public List<SysDataPermissionRule> getRulesByRoleId(Long roleId) {
        return ruleService.getRulesByRoleId(roleId);
    }

    /**
     * 根据菜单ID获取权限规则列表
     */
    public List<SysDataPermissionRule> getRulesByMenuId(Long menuId) {
        return ruleService.getRulesByMenuId(menuId);
    }

    /**
     * 根据表名获取权限规则列表
     */
    public List<SysDataPermissionRule> getRulesByTableName(String tableName) {
        return ruleService.getRulesByTableName(tableName);
    }

    /**
     * 保存权限规则
     */
    public boolean saveRule(SysDataPermissionRule rule) {
        return ruleService.save(rule);
    }

    /**
     * 更新权限规则
     */
    public boolean updateRule(SysDataPermissionRule rule) {
        return ruleService.updateById(rule);
    }

    /**
     * 删除权限规则
     */
    public boolean deleteRule(Long id) {
        return ruleService.removeById(id);
    }

    /**
     * 测试规则表达式
     */
    public boolean testRuleExpression(String expression, Object context) {
        // 这里可以调用现有的规则测试服务
        return true;
    }
}