package com.micro.platform.system.controller;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 测试数据权限规则请求对象
 */
@Data
@Schema(description = "测试数据权限规则请求")
public class TestDataPermissionRuleRequest {

    @Schema(description = "SpEL表达式")
    private String expression;

    @Schema(description = "上下文变量")
    private Map<String, Object> contextVariables;
}