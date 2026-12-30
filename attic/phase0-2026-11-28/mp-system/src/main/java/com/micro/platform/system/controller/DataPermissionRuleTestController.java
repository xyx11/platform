package com.micro.platform.system.controller;

import com.micro.platform.common.core.controller.BaseController;
import com.micro.platform.system.dto.ExpressionValidationResponse;
import com.micro.platform.system.dto.TestDataPermissionRuleResponse;
import com.micro.platform.system.service.SysDataPermissionRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 数据权限规则测试控制器
 */
@RestController
@RequestMapping("/system/data-permission-rule")
public class DataPermissionRuleTestController extends BaseController {

    @Autowired
    private SysDataPermissionRuleService dataPermissionRuleService;

    /**
     * 测试数据权限规则
     *
     * @param request 请求参数
     * @return 测试结果
     */
    @PostMapping("/test")
    public TestDataPermissionRuleResponse testRule(@RequestBody Map<String, Object> request) {
        String expression = (String) request.get("expression");
        Map<String, Object> contextVariables = (Map<String, Object>) request.get("contextVariables");
        return dataPermissionRuleService.testRule(expression, contextVariables);
    }

    /**
     * 验证表达式语法
     *
     * @param request 请求参数
     * @return 验证结果
     */
    @PostMapping("/validate-expression")
    public ExpressionValidationResponse validateExpression(@RequestBody Map<String, Object> request) {
        String expression = (String) request.get("expression");
        Map<String, Object> contextVariables = (Map<String, Object>) request.get("contextVariables");
        return dataPermissionRuleService.validateExpression(expression, contextVariables);
    }
}