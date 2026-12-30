package com.micro.platform.system.service.impl;

import com.micro.platform.system.entity.SysDataPermissionRule;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 数据权限规则测试服务
 */
@Service
public class DataPermissionRuleTestService {

    private final DataPermissionExpressionEvaluator expressionEvaluator;

    public DataPermissionRuleTestService(DataPermissionExpressionEvaluator expressionEvaluator) {
        this.expressionEvaluator = expressionEvaluator;
    }

    /**
     * 测试规则表达式是否有效
     */
    public boolean testRuleExpression(String expression, Map<String, Object> contextVariables) {
        try {
            return expressionEvaluator.evaluateExpression(expression, contextVariables);
        } catch (Exception e) {
            // 记录错误并返回false
            return false;
        }
    }

    /**
     * 构建测试用的上下文变量
     */
    public Map<String, Object> buildTestContext(Long userId, Long roleId, Long deptId, String request) {
        Map<String, Object> context = new HashMap<>();
        context.put("userId", userId);
        context.put("roleIds", new Long[]{roleId});
        context.put("deptId", deptId);
        context.put("request", request);
        return context;
    }
}