package com.micro.platform.system.service.impl;

import com.micro.platform.common.core.service.IDataScopeService;
import com.micro.platform.system.entity.SysDataPermissionRule;
import com.micro.platform.system.mapper.SysDataPermissionRuleMapper;
import com.micro.platform.system.mapper.SysRoleMapper;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据库驱动的数据权限规则服务。
 */
@Service
public class DataScopeServiceImpl implements IDataScopeService {

    private final SysDataPermissionRuleMapper ruleMapper;
    private final SysRoleMapper roleMapper;
    private final ExpressionParser expressionParser = new SpelExpressionParser();

    public DataScopeServiceImpl(SysDataPermissionRuleMapper ruleMapper, SysRoleMapper roleMapper) {
        this.ruleMapper = ruleMapper;
        this.roleMapper = roleMapper;
    }

    @Override
    public List<Long> getActiveRoleIdsByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }
        List<Long> roleIds = roleMapper.selectActiveRoleIdsByUserId(userId);
        return roleIds == null ? List.of() : roleIds;
    }

    @Override
    public List<Map<String, Object>> getDataPermissionRules(Long roleId, Long menuId) {
        if (roleId == null || menuId == null) {
            return List.of();
        }
        List<SysDataPermissionRule> rows = ruleMapper.selectByRoleAndMenu(roleId, menuId);
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        List<Map<String, Object>> rules = new ArrayList<>(rows.size());
        for (SysDataPermissionRule row : rows) {
            rules.add(toMap(row));
        }
        return rules;
    }

    private Map<String, Object> toMap(SysDataPermissionRule row) {
        Map<String, Object> rule = new LinkedHashMap<>();
        rule.put("id", row.getId());
        rule.put("roleId", row.getRoleId());
        rule.put("menuId", row.getMenuId());
        rule.put("tableName", row.getTableName());
        rule.put("permissionType", row.getPermissionType());
        rule.put("ruleExpression", row.getRuleExpression());
        rule.put("dataFilter", row.getDataFilter());
        rule.put("allowedColumns", row.getAllowedColumns());
        rule.put("deniedColumns", row.getDeniedColumns());
        rule.put("remark", row.getRemark());
        rule.put("description", row.getRemark());
        return rule;
    }

    @Override
    public boolean evaluateSpelExpression(String expression, Map<String, Object> context) {
        try {
            if (expression == null || expression.trim().isEmpty()) {
                return true;
            }

            Expression spelExpression = expressionParser.parseExpression(expression);
            // 规则表达式来自数据库，禁止类型引用、构造器、Bean 引用和属性写入，
            // 避免 T(java.lang.Runtime) 之类的表达式获得任意代码执行能力。
            EvaluationContext evalContext = SimpleEvaluationContext.forReadOnlyDataBinding().build();
            if (context != null) {
                for (Map.Entry<String, Object> entry : context.entrySet()) {
                    evalContext.setVariable(entry.getKey(), entry.getValue());
                }
            }

            Boolean result = spelExpression.getValue(evalContext, Boolean.class);
            return result != null && result;
        } catch (Exception e) {
            // 解析或求值失败时拒绝，不向调用方泄露表达式内部信息。
            return false;
        }
    }

    @Override
    public String generateSqlWhereCondition(List<Map<String, Object>> rules, String tableName) {
        if (rules == null || rules.isEmpty()) {
            return "";
        }

        StringBuilder whereClause = new StringBuilder();
        boolean hasConditions = false;
        String requestedTable = tableName == null ? null : tableName.trim();
        boolean tableScoped = requestedTable != null && !requestedTable.isEmpty()
                && !"unknown_table".equalsIgnoreCase(requestedTable);

        for (Map<String, Object> rule : rules) {
            if (rule == null) {
                continue;
            }
            // 一个菜单可能配置多张表的规则；调用方指定真实表名时只拼接该表的规则。
            Object ruleTable = rule.get("tableName");
            if (tableScoped && ruleTable instanceof String candidate
                    && !candidate.isBlank() && !requestedTable.equalsIgnoreCase(candidate.trim())) {
                continue;
            }
            // 只有 row-level（permissionType=1）规则才能生成 WHERE 条件；缺省值视为旧数据兼容。
            Object permissionType = rule.get("permissionType");
            if (permissionType != null
                    && !(permissionType instanceof Number type && type.intValue() == 1)) {
                continue;
            }
            Object expression = rule.get("ruleExpression");
            if (expression instanceof String text && !text.isBlank()) {
                if (hasConditions) {
                    whereClause.append(" AND ");
                }
                whereClause.append("(").append(text).append(")");
                hasConditions = true;
            }
        }

        return hasConditions ? "WHERE " + whereClause : "";
    }
}
