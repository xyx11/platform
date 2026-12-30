package com.micro.platform.system.dto;

import lombok.Data;

/**
 * 数据权限规则测试响应对象
 */
@Data
public class TestDataPermissionRuleResponse {

    /**
     * 是否通过测试
     */
    private Boolean passed;

    /**
     * 测试消息
     */
    private String message;

    /**
     * 测试结果
     */
    private Object result;

    /**
     * 是否有效（仅用于表达式验证）
     */
    private Boolean valid;

    /**
     * 错误信息（仅用于表达式验证）
     */
    private String error;
}