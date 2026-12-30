package com.micro.platform.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.micro.platform.system.entity.WorkflowFormBinding;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作流表单绑定 Mapper
 *
 * <p>SQL 统一维护在 resources/mapper/WorkflowFormBindingMapper.xml，避免注解与 XML
 * 声明同一 statement 导致 MyBatis 启动时重复映射告警。</p>
 */
@Mapper
public interface WorkflowFormBindingMapper extends BaseMapper<WorkflowFormBinding> {

    /**
     * 查询表单绑定列表
     */
    List<WorkflowFormBinding> selectBindings(@Param("processDefinitionKey") String processDefinitionKey,
                                              @Param("taskDefinitionKey") String taskDefinitionKey);

    /**
     * 查询流程的所有表单绑定
     */
    List<WorkflowFormBinding> selectProcessBindings(@Param("processDefinitionKey") String processDefinitionKey);

    /**
     * 查询启动表单
     */
    WorkflowFormBinding selectStartForm(@Param("processKey") String processKey);

    /**
     * 查询任务表单
     */
    WorkflowFormBinding selectTaskForm(@Param("taskDefinitionKey") String taskDefinitionKey);

    /**
     * 删除指定任务的绑定
     */
    void deleteByTaskKey(@Param("processDefinitionKey") String processDefinitionKey,
                         @Param("taskDefinitionKey") String taskDefinitionKey);

    /**
     * 删除指定流程的所有绑定
     */
    void deleteByProcessKey(@Param("processDefinitionKey") String processDefinitionKey);
}
