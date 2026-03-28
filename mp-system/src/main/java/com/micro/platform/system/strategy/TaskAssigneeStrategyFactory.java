package com.micro.platform.system.strategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 任务分配策略工厂
 */
@Component
public class TaskAssigneeStrategyFactory {

    private static final Logger log = LoggerFactory.getLogger(TaskAssigneeStrategyFactory.class);

    @Autowired
    private Map<String, TaskAssigneeStrategy> strategies;

    /**
     * 获取任务分配策略
     */
    public TaskAssigneeStrategy getStrategy(String strategyType) {
        TaskAssigneeStrategy strategy = strategies.get(strategyType);
        if (strategy == null) {
            log.warn("未找到任务分配策略：{}，使用默认策略", strategyType);
            return strategies.get("defaultAssigneeStrategy");
        }
        return strategy;
    }
}