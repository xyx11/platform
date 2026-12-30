package com.micro.platform.common.core.util;

import java.util.HashMap;
import java.util.Map;

/**
 * 数据权限工具类
 */
public class DataScopeUtil {

    /**
     * 构建SpEL表达式上下文
     * @param userId 用户ID
     * @param roleIds 角色ID列表
     * @param deptId 部门ID
     * @return 上下文Map
     */
    public static Map<String, Object> buildSpelContext(Long userId, Long deptId, Long[] roleIds) {
        Map<String, Object> context = new HashMap<>();

        context.put("userId", userId);
        context.put("deptId", deptId);
        context.put("roleIds", roleIds);

        return context;
    }
}