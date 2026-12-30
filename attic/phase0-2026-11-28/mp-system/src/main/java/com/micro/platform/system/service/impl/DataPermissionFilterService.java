package com.micro.platform.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.micro.platform.system.entity.SysDataPermissionRule;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 数据权限过滤服务
 */
@Service
public class DataPermissionFilterService {

    private final DataPermissionExpressionEvaluator expressionEvaluator;

    public DataPermissionFilterService(DataPermissionExpressionEvaluator expressionEvaluator) {
        this.expressionEvaluator = expressionEvaluator;
    }

    /**
     * 根据规则生成SQL WHERE条件
     */
    public String generateSqlFilter(List<SysDataPermissionRule> rules, Map<String, Object> contextVariables) {
        if (rules == null || rules.isEmpty()) {
            return "";
        }

        StringBuilder sqlCondition = new StringBuilder();

        for (int i = 0; i < rules.size(); i++) {
            SysDataPermissionRule rule = rules.get(i);

            // 只处理行级权限规则
            if (rule.getPermissionType() != null && rule.getPermissionType() == 1) {
                if (i > 0) {
                    sqlCondition.append(" AND ");
                }

                // 如果有dataFilter字段，直接使用
                if (rule.getDataFilter() != null && !rule.getDataFilter().isEmpty()) {
                    sqlCondition.append(rule.getDataFilter());
                }
                // 否则解析规则表达式
                else if (rule.getRuleExpression() != null && !rule.getRuleExpression().isEmpty()) {
                    try {
                        boolean result = expressionEvaluator.evaluateExpression(rule.getRuleExpression(), contextVariables);
                        if (!result) {
                            // 如果规则不满足，添加一个永远为假的条件
                            sqlCondition.append("1=0");
                        } else {
                            // 如果规则满足，添加一个恒成立的条件
                            sqlCondition.append("1=1");
                        }
                    } catch (Exception e) {
                        // 解析失败时，默认不筛选数据
                        sqlCondition.append("1=1");
                    }
                }
            }
        }

        return sqlCondition.toString();
    }

    /**
     * 构建查询条件包装器
     */
    public QueryWrapper<?> buildQueryWrapper(QueryWrapper<?> queryWrapper, List<SysDataPermissionRule> rules,
                                           Map<String, Object> contextVariables) {
        String filter = generateSqlFilter(rules, contextVariables);
        if (filter != null && !filter.isEmpty() && !"1=1".equals(filter)) {
            queryWrapper.apply(filter);
        }
        return queryWrapper;
    }
}