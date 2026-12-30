package com.micro.platform.common.core.service;

import java.util.List;
import java.util.Map;

/**
 * 数据权限服务接口
 */
public interface IDataScopeService {

    /**
     * 查询用户当前启用的角色 ID（数据权限以数据库当前角色为准，不信任登录时快照）
     * @param userId 用户 ID
     * @return 启用且未删除的角色 ID
     */
    List<Long> getActiveRoleIdsByUserId(Long userId);

    /**
     * 根据用户角色和菜单获取数据权限规则
     * @param roleId 角色ID
     * @param menuId 菜单ID
     * @return 权限规则列表
     */
    List<Map<String, Object>> getDataPermissionRules(Long roleId, Long menuId);

    /**
     * 评估SpEL表达式
     * @param expression 表达式字符串
     * @param context 上下文对象
     * @return 评估结果
     */
    boolean evaluateSpelExpression(String expression, Map<String, Object> context);

    /**
     * 根据规则生成SQL WHERE条件
     * @param rules 权限规则列表
     * @param tableName 表名
     * @return WHERE条件字符串
     */
    String generateSqlWhereCondition(List<Map<String, Object>> rules, String tableName);
}
