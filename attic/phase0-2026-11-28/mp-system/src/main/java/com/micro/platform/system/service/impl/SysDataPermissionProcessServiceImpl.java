package com.micro.platform.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.service.impl.ServiceImplX;
import com.micro.platform.system.dto.ProcessDefinitionResponse;
import com.micro.platform.system.entity.SysDataPermissionProcess;
import com.micro.platform.system.mapper.SysDataPermissionProcessMapper;
import com.micro.platform.system.service.SysDataPermissionProcessService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 数据权限流程服务实现
 */
@Service
public class SysDataPermissionProcessServiceImpl extends ServiceImplX<SysDataPermissionProcessMapper, SysDataPermissionProcess> implements SysDataPermissionProcessService {

    @Autowired
    private SysDataPermissionProcessMapper processMapper;

    @Override
    public Page<SysDataPermissionProcess> selectPage(Page<SysDataPermissionProcess> page, String processName) {
        LambdaQueryWrapper<SysDataPermissionProcess> wrapper = new LambdaQueryWrapper<>();
        if (processName != null && !processName.isEmpty()) {
            wrapper.like(SysDataPermissionProcess::getProcessName, processName);
        }
        wrapper.orderByDesc(SysDataPermissionProcess::getCreateTime);
        return this.selectPage(page, wrapper);
    }

    @Override
    public List<SysDataPermissionProcess> selectAllProcesses() {
        LambdaQueryWrapper<SysDataPermissionProcess> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(SysDataPermissionProcess::getCreateTime);
        return this.selectList(wrapper);
    }

    @Override
    public ProcessDefinitionResponse getProcessDefinition(Long processId) {
        SysDataPermissionProcess process = this.selectById(processId);
        if (process != null) {
            ProcessDefinitionResponse response = new ProcessDefinitionResponse();
            response.setId(process.getId());
            response.setProcessName(process.getProcessName());
            response.setDescription(process.getDescription());
            response.setProcessDefinition(process.getProcessDefinition());
            response.setStatus(process.getStatus());
            response.setCreateTime(process.getCreateTime());
            return response;
        }
        return null;
    }

    @Override
    public boolean validateProcessDefinition(String processDefinition) {
        // 简单的JSON格式验证
        if (processDefinition == null || processDefinition.isEmpty()) {
            return false;
        }
        return processDefinition.trim().startsWith("{") &&
               processDefinition.trim().endsWith("}");
    }
}