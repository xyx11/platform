package com.micro.platform.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.micro.platform.system.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色 Mapper 接口
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 根据角色编码查询启用角色 ID
     */
    @Select("SELECT role_id FROM sys_role WHERE role_code = #{roleCode} AND status = 1 AND deleted = 0 LIMIT 1")
    Long selectRoleIdByCode(@Param("roleCode") String roleCode);

    /**
     * 查询用户的启用角色 ID 列表（用于登录会话的数据权限上下文）。
     */
    @Select("SELECT DISTINCT r.role_id FROM sys_role r " +
            "INNER JOIN sys_user_role ur ON r.role_id = ur.role_id " +
            "WHERE ur.user_id = #{userId} AND r.status = 1 AND r.deleted = 0 " +
            "AND EXISTS (SELECT 1 FROM sys_user u WHERE u.user_id = #{userId} " +
            "AND u.status = 1 AND u.deleted = 0)")
    List<Long> selectActiveRoleIdsByUserId(@Param("userId") Long userId);

    /**
     * 根据用户 ID 查询角色 ID 列表
     */
    List<Long> selectRoleIdsByUserId(@Param("userId") Long userId);

    /**
     * 根据角色 ID 查询菜单 ID 列表
     */
    List<Long> selectMenuIdsByRoleId(@Param("roleId") Long roleId);

    /**
     * 删除角色的菜单关联
     */
    int deleteRoleMenus(@Param("roleId") Long roleId);

    /**
     * 批量插入角色菜单关联
     */
    int batchInsertRoleMenus(@Param("roleId") Long roleId, @Param("menuIds") List<Long> menuIds);

    /**
     * 统计角色下的用户数量
     */
    int countUsersByRoleId(@Param("roleId") Long roleId);
}
