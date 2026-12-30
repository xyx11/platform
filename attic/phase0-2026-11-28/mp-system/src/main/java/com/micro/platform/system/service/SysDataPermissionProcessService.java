package com.micro.platform.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.service.IServiceX;
import com.micro.platform.system.dto.ProcessDefinitionResponse;
import com.micro.platform.system.entity.SysDataPermissionProcess;

import java.util.List;

/**
 * 数据权限流程服务接口
 */
public interface SysDataPermissionProcessService extends IServiceX<SysDataPermissionProcess> {

    /**
     * 分页查询流程定义
     *
     * @param page         分页对象
     * @param processName  流程名称
     * @return 分页结果
     */
    Page<SysDataPermissionProcess> selectPage(Page<SysDataPermissionProcess> page, String processName);

    /**
     * 查询所有流程定义
     *
     * @return 流程列表
     */
    List<SysDataPermissionProcess> selectAllProcesses();

    /**
     * 获取流程定义详情
     *
     * @param processId 流程ID
     * @return 流程定义响应
     */
    ProcessDefinitionResponse getProcessDefinition(Long processId);

    /**
     * 验证流程定义格式
     *
     * @param processDefinition 流程定义JSON
     * @return 是否有效
     */
    boolean validateProcessDefinition(String processDefinition);
}