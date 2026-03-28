package com.micro.platform.system.strategy;

import com.micro.platform.system.entity.SysDept;
import com.micro.platform.system.entity.SysPost;
import com.micro.platform.system.mapper.SysDeptMapper;
import com.micro.platform.system.mapper.SysPostMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 默认任务分配策略
 */
@Component("defaultAssigneeStrategy")
public class DefaultTaskAssigneeStrategy implements TaskAssigneeStrategy {

    private static final Logger log = LoggerFactory.getLogger(DefaultTaskAssigneeStrategy.class);

    @Autowired
    private SysDeptMapper sysDeptMapper;

    @Autowired
    private SysPostMapper sysPostMapper;

    @Override
    public String getAssignee(String assigneeType, String assignee, String currentUserId) {
        if (assignee == null || assignee.isEmpty()) {
            return currentUserId; // 默认为当前用户
        }

        switch (assigneeType) {
            case "user":
                // 直接使用配置的用户ID
                return assignee;
            case "deptManager":
                // 查询部门负责人
                return getDeptManager(assignee);
            case "position":
                // 根据岗位查询用户
                return getUserByPosition(assignee);
            case "variable":
                // 从流程变量中获取（这种情况不在这里处理）
                return null;
            default:
                // 默认返回配置的值
                return assignee;
        }
    }

    /**
     * 获取部门负责人
     */
    private String getDeptManager(String deptId) {
        try {
            SysDept dept = sysDeptMapper.selectById(deptId);
            if (dept != null && dept.getLeader() != null && !dept.getLeader().isEmpty()) {
                return dept.getLeader();
            }
        } catch (Exception e) {
            log.warn("获取部门负责人失败：{}", e.getMessage());
        }
        return null;
    }

    /**
     * 根据岗位获取用户
     */
    private String getUserByPosition(String postCode) {
        try {
            // 查询岗位信息
            // 注意：当前系统没有用户-岗位关联表，这里只是示例
            // 实际项目中需要根据实际情况调整
            return null;
        } catch (Exception e) {
            log.warn("根据岗位查询用户失败：{}", e.getMessage());
        }
        return null;
    }
}