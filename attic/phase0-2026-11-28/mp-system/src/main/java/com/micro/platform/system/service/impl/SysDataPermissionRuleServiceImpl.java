package com.micro.platform.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.service.impl.ServiceImplX;
import com.micro.platform.system.dto.DataPermissionRuleDTO;
import com.micro.platform.system.dto.TestDataPermissionRuleResponse;
import com.micro.platform.system.entity.SysDataPermissionProcess;
import com.micro.platform.system.entity.SysDataPermissionRule;
import com.micro.platform.system.mapper.SysDataPermissionProcessMapper;
import com.micro.platform.system.mapper.SysDataPermissionRuleMapper;
import com.micro.platform.system.service.SysDataPermissionProcessService;
import com.micro.platform.system.service.SysDataPermissionRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 数据权限规则服务实现
 */
@Service
public class SysDataPermissionRuleServiceImpl extends ServiceImplX<SysDataPermissionRuleMapper, SysDataPermissionRule> implements SysDataPermissionRuleService {

    @Autowired
    private SysDataPermissionRuleMapper ruleMapper;

    @Autowired
    private SysDataPermissionProcessMapper processMapper;

    @Autowired
    private SysDataPermissionProcessService processService;

    @Override
    public Page<SysDataPermissionRule> selectPage(Page<SysDataPermissionRule> page, DataPermissionRuleDTO ruleDTO) {
        LambdaQueryWrapper<SysDataPermissionRule> wrapper = new LambdaQueryWrapper<>();
        if (ruleDTO.getRoleId() != null) {
            wrapper.eq(SysDataPermissionRule::getRoleId, ruleDTO.getRoleId());
        }
        if (ruleDTO.getMenuId() != null) {
            wrapper.eq(SysDataPermissionRule::getMenuId, ruleDTO.getMenuId());
        }
        if (ruleDTO.getTableName() != null && !ruleDTO.getTableName().isEmpty()) {
            wrapper.like(SysDataPermissionRule::getTableName, ruleDTO.getTableName());
        }
        if (ruleDTO.getStatus() != null) {
            wrapper.eq(SysDataPermissionRule::getStatus, ruleDTO.getStatus());
        }
        wrapper.orderByDesc(SysDataPermissionRule::getCreateTime);
        return this.selectPage(page, wrapper);
    }

    @Override
    public List<SysDataPermissionRule> selectByRoleId(Long roleId) {
        LambdaQueryWrapper<SysDataPermissionRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysDataPermissionRule::getRoleId, roleId);
        wrapper.eq(SysDataPermissionRule::getStatus, 1); // 只查询启用的规则
        wrapper.orderByAsc(SysDataPermissionRule::getSort);
        return this.selectList(wrapper);
    }

    @Override
    public List<SysDataPermissionRule> selectByMenuId(Long menuId) {
        LambdaQueryWrapper<SysDataPermissionRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysDataPermissionRule::getMenuId, menuId);
        wrapper.eq(SysDataPermissionRule::getStatus, 1); // 只查询启用的规则
        wrapper.orderByAsc(SysDataPermissionRule::getSort);
        return this.selectList(wrapper);
    }

    @Override
    public DataPermissionRuleDTO getRolePermissionConfig(Long roleId) {
        DataPermissionRuleDTO config = new DataPermissionRuleDTO();
        config.setRoleId(roleId);

        // 获取该角色的所有权限规则
        List<SysDataPermissionRule> rules = this.selectByRoleId(roleId);
        config.setRules(rules);

        // 获取该角色关联的流程定义
        SysDataPermissionProcess process = processService.getProcessDefinition(roleId);
        if (process != null) {
            config.setProcessDefinition(process.getProcessDefinition());
        }

        return config;
    }

    @Override
    public TestDataPermissionRuleResponse validateExpression(String expression, Object contextVariables) {
        TestDataPermissionRuleResponse response = new TestDataPermissionRuleResponse();

        // 简单的表达式验证
        if (expression == null || expression.isEmpty()) {
            response.setValid(false);
            response.setMessage("表达式不能为空");
            return response;
        }

        // 检查是否包含不安全的函数
        String lowerExpression = expression.toLowerCase();
        if (lowerExpression.contains("javascript:") ||
            lowerExpression.contains("eval") ||
            lowerExpression.contains("setTimeout") ||
            lowerExpression.contains("setInterval")) {
            response.setValid(false);
            response.setMessage("表达式包含不安全的函数");
            return response;
        }

        // 检查SQL注入关键字
        if (lowerExpression.contains("select") ||
            lowerExpression.contains("insert") ||
            lowerExpression.contains("update") ||
            lowerExpression.contains("delete")) {
            response.setValid(false);
            response.setMessage("表达式包含SQL注入关键字");
            return response;
        }

        // 检查长度限制
        if (expression.length() > 1000) {
            response.setValid(false);
            response.setMessage("表达式长度超过限制（最大1000字符）");
            return response;
        }

        // 表达式格式验证通过
        response.setValid(true);
        response.setMessage("表达式语法正确");
        response.setError(null);

        return response;
    }
}