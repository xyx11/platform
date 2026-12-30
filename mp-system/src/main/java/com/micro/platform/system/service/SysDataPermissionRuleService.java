package com.micro.platform.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.system.entity.SysDataPermissionRule;

import java.util.List;

/**
 * 数据权限规则服务接口
 */
public interface SysDataPermissionRuleService extends IService<SysDataPermissionRule> {

    /**
     * 根据角色ID和菜单ID获取数据权限规则
     * @param roleId 角色ID
     * @param menuId 菜单ID
     * @return 权限规则列表
     */
    List<SysDataPermissionRule> getRulesByRoleAndMenu(Long roleId, Long menuId);

    /**
     * 根据角色ID获取数据权限规则
     * @param roleId 角色ID
     * @return 权限规则列表
     */
    List<SysDataPermissionRule> getRulesByRoleId(Long roleId);

    /**
     * 分页查询数据权限规则（管理端配置列表）。
     */
    Page<SysDataPermissionRule> selectRulePage(Long roleId, Long menuId, String tableName,
                                               Integer permissionType, Integer status,
                                               Integer pageNum, Integer pageSize);

    /**
     * 校验并新增规则，返回生成的规则 ID。
     */
    Long createRule(SysDataPermissionRule rule);

    /**
     * 校验并更新规则。
     */
    void updateRule(SysDataPermissionRule rule);

    /**
     * 删除规则；规则不存在时返回业务 404。
     */
    void deleteRule(Long ruleId);
}
