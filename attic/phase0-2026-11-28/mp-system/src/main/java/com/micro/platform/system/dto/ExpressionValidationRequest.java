package com.micro.platform.system.dto;

import java.util.Map;

/**
 * 表达式验证请求
 */
public class ExpressionValidationRequest {
    /**
     * SpEL表达式
     */
    private String expression;

    /**
     * 上下文变量
     */
    private Map<String, Object> contextVariables;

    public String getExpression() {
        return expression;
    }

    public void setExpression(String expression) {
        this.expression = expression;
    }

    public Map<String, Object> getContextVariables() {
        return contextVariables;
    }

    public void setContextVariables(Map<String, Object> contextVariables) {
        this.contextVariables = contextVariables;
    }
}