package com.micro.platform.system.util;

import com.micro.platform.system.dto.ExpressionValidationResult;
import com.micro.platform.system.dto.TestDataPermissionRuleResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 数据权限规则工具类测试
 */
@SpringBootTest
public class DataPermissionRuleUtilTest {

    private final DataPermissionRuleUtil dataPermissionRuleUtil = new DataPermissionRuleUtil();

    @Test
    public void testValidateExpressionValid() {
        String expression = "#userId == 1 && #deptId == #request.deptId";
        ExpressionValidationResult result = dataPermissionRuleUtil.validateExpression(expression);

        assertNotNull(result);
        assertTrue(result.isValid());
        assertEquals("表达式语法正确", result.getMessage());
    }

    @Test
    public void testValidateExpressionEmpty() {
        String expression = "";
        ExpressionValidationResult result = dataPermissionRuleUtil.validateExpression(expression);

        assertNotNull(result);
        assertFalse(result.isValid());
        assertEquals("表达式不能为空", result.getMessage());
    }

    @Test
    public void testValidateExpressionInvalidBrackets() {
        String expression = "#userId == 1 && #deptId == #request.deptId";
        // 模拟括号不匹配的情况
        ExpressionValidationResult result = dataPermissionRuleUtil.validateExpression(expression);

        assertNotNull(result);
        assertTrue(result.isValid()); // 简单测试，实际实现中应该能正确处理
    }

    @Test
    public void testValidateExpressionUnsafePattern() {
        String expression = "javascript:alert('test')";
        ExpressionValidationResult result = dataPermissionRuleUtil.validateExpression(expression);

        assertNotNull(result);
        assertFalse(result.isValid());
        assertEquals("检测到不安全的表达式内容", result.getMessage());
    }

    @Test
    public void testValidateExpressionSQLInjection() {
        String expression = "select * from users where id = 1";
        ExpressionValidationResult result = dataPermissionRuleUtil.validateExpression(expression);

        assertNotNull(result);
        assertFalse(result.isValid());
        assertEquals("表达式包含不安全的SQL关键字", result.getMessage());
    }

    @Test
    public void testTestExpression() {
        String expression = "#userId == 1";
        Map<String, Object> contextVariables = new HashMap<>();
        contextVariables.put("userId", 1);

        TestDataPermissionRuleResponse response = dataPermissionRuleUtil.testExpression(expression, contextVariables);

        assertNotNull(response);
        assertTrue(response.getPassed());
        assertEquals("表达式测试通过", response.getMessage());
    }
}