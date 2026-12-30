package com.micro.platform.system.service;

import com.micro.platform.system.dto.ExpressionValidationResponse;
import com.micro.platform.system.dto.TestDataPermissionRuleResponse;
import com.micro.platform.system.service.impl.SysDataPermissionRuleServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 数据权限规则服务测试
 */
@SpringBootTest
public class SysDataPermissionRuleServiceTest {

    private final SysDataPermissionRuleServiceImpl dataPermissionRuleService = new SysDataPermissionRuleServiceImpl();

    @Test
    public void testValidateExpressionValid() {
        String expression = "#userId == 1 && #deptId == #request.deptId";
        Map<String, Object> contextVariables = new HashMap<>();

        ExpressionValidationResponse response = dataPermissionRuleService.validateExpression(expression, contextVariables);

        assertNotNull(response);
        assertTrue(response.isValid());
        assertEquals("表达式语法正确", response.getMessage());
    }

    @Test
    public void testValidateExpressionEmpty() {
        String expression = "";
        Map<String, Object> contextVariables = new HashMap<>();

        ExpressionValidationResponse response = dataPermissionRuleService.validateExpression(expression, contextVariables);

        assertNotNull(response);
        assertFalse(response.isValid());
        assertEquals("表达式不能为空", response.getMessage());
    }

    @Test
    public void testValidateExpressionUnsafePattern() {
        String expression = "javascript:alert('test')";
        Map<String, Object> contextVariables = new HashMap<>();

        ExpressionValidationResponse response = dataPermissionRuleService.validateExpression(expression, contextVariables);

        assertNotNull(response);
        assertFalse(response.isValid());
        assertEquals("检测到不安全的表达式内容", response.getMessage());
    }

    @Test
    public void testValidateExpressionSQLInjection() {
        String expression = "select * from users where id = 1";
        Map<String, Object> contextVariables = new HashMap<>();

        ExpressionValidationResponse response = dataPermissionRuleService.validateExpression(expression, contextVariables);

        assertNotNull(response);
        assertFalse(response.isValid());
        assertEquals("表达式包含不安全的SQL关键字", response.getMessage());
    }

    @Test
    public void testTestRule() {
        String expression = "#userId == 1";
        Map<String, Object> contextVariables = new HashMap<>();
        contextVariables.put("userId", 1);

        TestDataPermissionRuleResponse response = dataPermissionRuleService.testRule(expression, contextVariables);

        assertNotNull(response);
        assertTrue(response.getPassed());
        assertEquals("表达式测试通过", response.getMessage());
    }
}