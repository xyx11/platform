package com.micro.platform.system.dto;

import lombok.Data;

import java.util.Date;

/**
 * 流程定义响应对象
 */
@Data
public class ProcessDefinitionResponse {

    /**
     * 流程ID
     */
    private Long id;

    /**
     * 流程名称
     */
    private String processName;

    /**
     * 流程描述
     */
    private String description;

    /**
     * 流程定义JSON
     */
    private String processDefinition;

    /**
     * 状态 (0:停用 1:启用)
     */
    private Integer status;

    /**
     * 创建时间
     */
    private Date createTime;
}