package com.micro.platform.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.micro.platform.system.entity.SysDataPermissionRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 数据权限规则 Mapper 接口
 */
@Mapper
public interface SysDataPermissionRuleMapper extends BaseMapper<SysDataPermissionRule> {

    /**
     * 根据角色ID和菜单ID查询数据权限规则
     * @param roleId 角色ID
     * @param menuId 菜单ID
     * @return 权限规则列表
     */
    @Select("SELECT * FROM sys_data_permission_rule WHERE role_id = #{roleId} AND menu_id = #{menuId} AND status = 1 AND deleted = 0")
    List<SysDataPermissionRule> selectByRoleAndMenu(@Param("roleId") Long roleId, @Param("menuId") Long menuId);

    /**
     * 根据角色ID查询数据权限规则
     * @param roleId 角色ID
     * @return 权限规则列表
     */
    @Select("SELECT * FROM sys_data_permission_rule WHERE role_id = #{roleId} AND status = 1 AND deleted = 0")
    List<SysDataPermissionRule> selectByRoleId(@Param("roleId") Long roleId);
}