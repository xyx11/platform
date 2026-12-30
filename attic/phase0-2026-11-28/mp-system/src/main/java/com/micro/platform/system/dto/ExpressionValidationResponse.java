package com.micro.platform.system.dto;

import lombok.Data;

/**
 * 表达式验证响应
 */
@Data
public class ExpressionValidationResponse {
    /**
     * 是否有效
     */
    private Boolean valid;

    /**
     * 消息
     */
    private String message;

    /**
     * 错误信息
     */
    private String error;
}