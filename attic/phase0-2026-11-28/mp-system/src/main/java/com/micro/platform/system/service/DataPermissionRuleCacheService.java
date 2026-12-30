package com.micro.platform.system.service;

import com.micro.platform.system.entity.SysDataPermissionRule;

import java.util.List;

/**
 * 数据权限规则缓存服务接口
 */
public interface DataPermissionRuleCacheService {

    /**
     * 根据角色ID获取规则列表
     *
     * @param roleId 角色ID
     * @return 规则列表
     */
    List<SysDataPermissionRule> getRulesByRoleId(Long roleId);

    /**
     * 根据角色ID和表名获取规则列表
     *
     * @param roleId 角色ID
     * @param tableName 表名
     * @return 规则列表
     */
    List<SysDataPermissionRule> getRulesByRoleIdAndTable(Long roleId, String tableName);

    /**
     * 清除角色的缓存规则
     *
     * @param roleId 角色ID
     */
    void clearRulesByRoleId(Long roleId);

    /**
     * 清除所有缓存规则
     */
    void clearAll();

    /**
     * 清除指定角色的缓存（包括所有相关缓存）
     *
     * @param roleId 角色ID
     */
    void clearCache(Long roleId);

    /**
     * 缓存规则列表
     *
     * @param roleId 角色ID
     * @param rules 规则列表
     */
    void cacheRulesByRoleId(Long roleId, List<SysDataPermissionRule> rules);

    /**
     * 缓存角色和表的规则列表
     *
     * @param roleId 角色ID
     * @param tableName 表名
     * @param rules 规则列表
     */
    void cacheRulesByRoleIdAndTable(Long roleId, String tableName, List<SysDataPermissionRule> rules);
}