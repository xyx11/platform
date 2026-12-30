package com.micro.platform.system.service.impl;

import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 数据权限表达式解析器
 */
@Service
public class DataPermissionExpressionEvaluator {

    private final ExpressionParser parser = new SpelExpressionParser();

    /**
     * 解析SpEL表达式
     */
    public boolean evaluateExpression(String expression, Map<String, Object> variables) {
        try {
            Expression exp = parser.parseExpression(expression);
            StandardEvaluationContext context = new StandardEvaluationContext();

            // 将变量添加到上下文中
            for (Map.Entry<String, Object> entry : variables.entrySet()) {
                context.setVariable(entry.getKey(), entry.getValue());
            }

            return exp.getValue(context, Boolean.class);
        } catch (Exception e) {
            // 记录错误日志，表达式解析失败时返回false
            return false;
        }
    }
}