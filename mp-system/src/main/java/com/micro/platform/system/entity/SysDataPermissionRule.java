package com.micro.platform.system.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.baomidou.mybatisplus.annotation.*;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据权限规则实体
 *
 * 用于定义细粒度的数据权限控制规则
 */
@TableName("sys_data_permission_rule")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SysDataPermissionRule implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 规则 ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 角色 ID
     */
    private Long roleId;

    /**
     * 菜单 ID
     */
    private Long menuId;

    /**
     * 表名
     */
    private String tableName;

    /**
     * 权限类型
     * 1-行级权限 2-列级权限 3-字段级权限
     */
    private Integer permissionType;

    /**
     * 规则表达式（行级 SQL 谓词，由 JSqlParser 严格解析，不是 SpEL）
     */
    private String ruleExpression;

    /**
     * 允许访问的字段（列级权限使用）
     */
    private String allowedColumns;

    /**
     * 禁止访问的字段（列级权限使用）
     */
    private String deniedColumns;

    /**
     * 数据过滤条件（行级权限使用）
     */
    private String dataFilter;

    /**
     * 状态 (0:停用 1:启用)
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建者 ID
     */
    private Long createBy;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新者 ID
     */
    private Long updateBy;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 删除标志 (0:正常 1:删除)
     */
    @TableLogic
    private Integer deleted;
}
