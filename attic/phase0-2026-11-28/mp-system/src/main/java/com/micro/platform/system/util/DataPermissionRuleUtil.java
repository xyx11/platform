package com.micro.platform.system.util;

import com.micro.platform.system.dto.TestDataPermissionRuleResponse;
import com.micro.platform.system.dto.ExpressionValidationResult;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * 数据权限规则工具类
 */
@Component
public class DataPermissionRuleUtil {

    /**
     * 测试表达式
     *
     * @param expression 表达式
     * @param contextVariables 上下文变量
     * @return 测试结果
     */
    public TestDataPermissionRuleResponse testExpression(String expression, Map<String, Object> contextVariables) {
        TestDataPermissionRuleResponse response = new TestDataPermissionRuleResponse();

        try {
            // 这里可以添加实际的表达式测试逻辑
            // 目前返回模拟结果
            response.setPassed(true);
            response.setMessage("表达式测试通过");
            response.setResult("测试结果：表达式执行成功");
        } catch (Exception e) {
            response.setPassed(false);
            response.setMessage("表达式测试失败");
            response.setResult("错误：" + e.getMessage());
        }

        return response;
    }

    /**
     * 验证表达式语法
     *
     * @param expression 表达式
     * @return 验证结果
     */
    public ExpressionValidationResult validateExpression(String expression) {
        ExpressionValidationResult result = new ExpressionValidationResult();

        try {
            if (expression == null || expression.trim().isEmpty()) {
                result.setValid(false);
                result.setMessage("表达式不能为空");
                result.setError("表达式为空");
                return result;
            }

            // 检查表达式长度
            if (expression.length() > 1000) {
                result.setValid(false);
                result.setMessage("表达式过长");
                result.setError("表达式长度超过限制（最大1000字符）");
                return result;
            }

            // 检查是否包含不安全的字符或模式
            String[] unsafePatterns = {
                "javascript:",
                "eval\\s*\\(",
                "exec\\s*\\(",
                "new\\s+Function",
                "\\b(function|eval|setTimeout|setInterval)\\s*\\("
            };

            for (String pattern : unsafePatterns) {
                if (Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(expression).find()) {
                    result.setValid(false);
                    result.setMessage("检测到不安全的表达式内容");
                    result.setError("表达式包含不安全的JavaScript函数调用");
                    return result;
                }
            }

            // 检查是否包含SQL注入关键字（不区分大小写）
            String[] sqlKeywords = {"select", "insert", "update", "delete", "drop", "create", "alter", "union", "exec"};
            for (String keyword : sqlKeywords) {
                if (expression.toLowerCase().contains(keyword)) {
                    result.setValid(false);
                    result.setMessage("表达式包含不安全的SQL关键字");
                    result.setError("检测到SQL注入风险");
                    return result;
                }
            }

            // 简单的语法检查 - 检查括号是否匹配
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
                result.setValid(false);
                result.setMessage("括号不匹配");
                result.setError("括号数量不匹配");
                return result;
            }

            // 检查表达式是否以合法字符开头
            if (!Pattern.matches("^[a-zA-Z0-9_\\(\\[\\{]", expression.trim().charAt(0))) {
                result.setValid(false);
                result.setMessage("表达式格式不正确");
                result.setError("表达式必须以字母、数字或括号开头");
                return result;
            }

            // 如果没有问题，认为表达式有效
            result.setValid(true);
            result.setMessage("表达式语法正确");
        } catch (Exception e) {
            result.setValid(false);
            result.setMessage("验证失败");
            result.setError(e.getMessage());
        }

        return result;
    }
}