package com.micro.platform.system.plugin;

import com.micro.platform.system.entity.SysDataPermissionRule;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据权限规则测试工具类
 */
public class DataPermissionTestUtil {

    private static final ExpressionParser parser = new SpelExpressionParser();

    /**
     * 测试表达式是否匹配
     *
     * @param expression 表达式
     * @param contextVariables 上下文变量
     * @return 测试结果
     */
    public static boolean testExpression(String expression, Map<String, Object> contextVariables) {
        try {
            StandardEvaluationContext context = new StandardEvaluationContext();

            // 设置上下文变量
            if (contextVariables != null) {
                for (Map.Entry<String, Object> entry : contextVariables.entrySet()) {
                    context.setVariable(entry.getKey(), entry.getValue());
                }
            }

            // 解析并执行表达式
            Boolean result = parser.parseExpression(expression).getValue(context, Boolean.class);
            return result != null && result;
        } catch (Exception e) {
            // 如果表达式解析失败，返回false
            return false;
        }
    }

    /**
     * 验证表达式的语法
     *
     * @param expression 表达式
     * @return 验证结果
     */
    public static boolean validateExpressionSyntax(String expression) {
        if (expression == null || expression.trim().isEmpty()) {
            return false;
        }

        try {
            // 检查括号是否匹配
            int parenthesesCount = 0;
            int bracketCount = 0;
            int braceCount = 0;

            for (char c : expression.toCharArray()) {
                if (c == '(') parenthesesCount++;
                else if (c == ')') parenthesesCount--;
                else if (c == '[') bracketCount++;
                else if (c == ']') bracketCount--;
                else if (c == '{') braceCount++;
                else if (c == '}') braceCount--;
            }

            if (parenthesesCount != 0 || bracketCount != 0 || braceCount != 0) {
                return false;
            }

            // 尝试解析表达式
            parser.parseExpression(expression);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 批量测试规则
     *
     * @param rules 规则列表
     * @param contextVariables 上下文变量
     * @return 测试结果
     */
    public static Map<String, Boolean> testRules(List<SysDataPermissionRule> rules,
                                                 Map<String, Object> contextVariables) {
        Map<String, Boolean> results = new HashMap<>();

        for (SysDataPermissionRule rule : rules) {
            if (rule != null && rule.getExpression() != null && !rule.getExpression().trim().isEmpty()) {
                boolean result = testExpression(rule.getExpression(), contextVariables);
                results.put(rule.getRuleName(), result);
            }
        }

        return results;
    }
}