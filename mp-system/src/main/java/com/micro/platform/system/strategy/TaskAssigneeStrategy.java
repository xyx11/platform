package com.micro.platform.system.strategy;

/**
 * 任务分配策略接口
 */
public interface TaskAssigneeStrategy {
    /**
     * 根据配置获取任务分配人
     */
    String getAssignee(String assigneeType, String assignee, String currentUserId);
}