package com.micro.platform.system.controller;

import com.micro.platform.common.core.result.Result;
import com.micro.platform.common.log.annotation.OperationLog;
import com.micro.platform.common.log.annotation.OperationType;
import com.micro.platform.common.security.util.SecurityUtil;
import com.micro.platform.system.service.WorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.flowable.engine.repository.ProcessDefinition;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 工作流 Controller
 */
@RestController
@RequestMapping("/system/workflow")
@Tag(name = "工作流管理")
public class WorkflowController {

    private final WorkflowService workflowService;

    public WorkflowController(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping("/start/{processDefinitionKey}")
    @Operation(summary = "启动流程")
    @PreAuthorize("@ss.hasPermission('system:workflow:start')")
    @OperationLog(module = "工作流", type = OperationType.OTHER)
    public Result<Map<String, Object>> startProcess(@PathVariable String processDefinitionKey,
                                                     @RequestParam String businessKey,
                                                     @RequestBody(required = false) Map<String, Object> variables) {
        ProcessInstance instance = workflowService.startProcess(processDefinitionKey, businessKey, variables);
        Map<String, Object> result = new HashMap<>();
        result.put("processInstanceId", instance.getProcessInstanceId());
        result.put("businessKey", businessKey);
        result.put("processDefinitionId", instance.getProcessDefinitionId());
        return Result.success(result);
    }

    @PostMapping("/instance/start")
    @Operation(summary = "启动流程实例（通过流程定义 ID）")
    @PreAuthorize("@ss.hasPermission('system:workflow:start')")
    @OperationLog(module = "工作流", type = OperationType.OTHER)
    public Result<Map<String, Object>> startProcessInstance(@RequestParam String processDefinitionId,
                                                             @RequestParam(required = false) String businessKey,
                                                             @RequestBody(required = false) Map<String, Object> variables) {
        ProcessInstance instance = workflowService.startProcessById(processDefinitionId, businessKey, variables);
        Map<String, Object> result = new HashMap<>();
        result.put("processInstanceId", instance.getProcessInstanceId());
        result.put("businessKey", instance.getBusinessKey());
        result.put("processDefinitionId", instance.getProcessDefinitionId());
        return Result.success(result);
    }


    @GetMapping("/todo")
    @Operation(summary = "获取待办任务")
    @OperationLog(module = "工作流", type = OperationType.QUERY)
    public Result<List<Map<String, Object>>> getTodoTasks() {
        String userId = SecurityUtil.getUserId().toString();
        List<Task> tasks = workflowService.getTodoTasks(userId);
        List<Map<String, Object>> result = tasks.stream().map(task -> {
            Map<String, Object> map = new HashMap<>();
            map.put("taskId", task.getId());
            map.put("taskName", task.getName());
            map.put("taskDefinitionKey", task.getTaskDefinitionKey());
            map.put("assignee", task.getAssignee());
            map.put("assigneeName", ""); // 可从用户服务获取
            map.put("createTime", task.getCreateTime());
            map.put("processInstanceId", task.getProcessInstanceId());
            map.put("processDefinitionId", task.getProcessDefinitionId());
            map.put("processInstanceName", ""); // 需要从流程实例获取
            map.put("priority", task.getPriority());
            map.put("description", task.getDescription());
            return map;
        }).collect(Collectors.toList());
        return Result.success(result);
    }

    @PostMapping("/complete/{taskId}")
    @Operation(summary = "完成任务")
    @PreAuthorize("@ss.hasPermission('system:workflow:complete')")
    @OperationLog(module = "工作流", type = OperationType.UPDATE)
    public Result<Void> completeTask(@PathVariable String taskId,
                                      @RequestBody(required = false) Map<String, Object> variables) {
        workflowService.completeTask(taskId, variables);
        return Result.success();
    }

    @GetMapping("/variables/{processInstanceId}")
    @Operation(summary = "获取流程变量")
    @PreAuthorize("@ss.hasPermission('system:workflow:query')")
    @OperationLog(module = "工作流", type = OperationType.QUERY)
    public Result<Map<String, Object>> getVariables(@PathVariable String processInstanceId) {
        Map<String, Object> variables = workflowService.getProcessVariables(processInstanceId);
        return Result.success(variables);
    }

    @DeleteMapping("/instance/{processInstanceId}")
    @Operation(summary = "删除流程实例")
    @PreAuthorize("@ss.hasPermission('system:workflow:delete')")
    @OperationLog(module = "工作流", type = OperationType.DELETE)
    public Result<Void> deleteProcessInstance(@PathVariable String processInstanceId,
                                               @RequestParam(required = false) String deleteReason) {
        workflowService.deleteProcess(processInstanceId, deleteReason != null ? deleteReason : "正常删除");
        return Result.success();
    }

    @PostMapping("/instance/suspend/{processInstanceId}")
    @Operation(summary = "挂起流程实例")
    @PreAuthorize("@ss.hasPermission('system:workflow:suspend')")
    @OperationLog(module = "工作流", type = OperationType.OTHER)
    public Result<Void> suspendProcess(@PathVariable String processInstanceId) {
        workflowService.suspendProcess(processInstanceId);
        return Result.success();
    }

    @PostMapping("/instance/activate/{processInstanceId}")
    @Operation(summary = "激活流程实例")
    @PreAuthorize("@ss.hasPermission('system:workflow:activate')")
    @OperationLog(module = "工作流", type = OperationType.OTHER)
    public Result<Void> activateProcess(@PathVariable String processInstanceId) {
        workflowService.activateProcess(processInstanceId);
        return Result.success();
    }

    @PostMapping("/definition/suspend/{processDefinitionId}")
    @Operation(summary = "挂起流程定义")
    @PreAuthorize("@ss.hasPermission('system:workflow:suspend')")
    @OperationLog(module = "工作流", type = OperationType.OTHER)
    public Result<Void> suspendProcessDefinition(@PathVariable String processDefinitionId) {
        workflowService.suspendProcessDefinition(processDefinitionId);
        return Result.success();
    }

    @PostMapping("/definition/activate/{processDefinitionId}")
    @Operation(summary = "激活流程定义")
    @PreAuthorize("@ss.hasPermission('system:workflow:activate')")
    @OperationLog(module = "工作流", type = OperationType.OTHER)
    public Result<Void> activateProcessDefinition(@PathVariable String processDefinitionId) {
        workflowService.activateProcessDefinition(processDefinitionId);
        return Result.success();
    }

    @PostMapping("/deploy")
    @Operation(summary = "部署流程定义")
    @PreAuthorize("@ss.hasPermission('system:workflow:deploy')")
    @OperationLog(module = "工作流", type = OperationType.OTHER)
    public Result<Map<String, Object>> deploy(@RequestParam String name,
                                               @RequestParam String bpmnXml) {
        Map<String, Object> result = workflowService.deployProcessDefinition(name, bpmnXml);
        return Result.success(result);
    }

    @PostMapping("/save")
    @Operation(summary = "保存流程定义")
    @PreAuthorize("@ss.hasPermission('system:workflow:save')")
    @OperationLog(module = "工作流", type = OperationType.INSERT)
    public Result<Void> saveDefinition(@RequestBody Map<String, String> params) {
        String name = params.get("name");
        String bpmnXml = params.get("bpmnXml");
        String category = params.get("category");
        workflowService.saveProcessDefinition(name, bpmnXml, category);
        return Result.success();
    }

    @GetMapping("/definition/list")
    @Operation(summary = "获取流程定义列表")
    @PreAuthorize("@ss.hasPermission('system:workflow:query')")
    @OperationLog(module = "工作流", type = OperationType.QUERY)
    public Result<Map<String, Object>> getProcessDefinitions(@RequestParam(required = false) String category) {
        Map<String, Object> result = workflowService.getProcessDefinitions(category);
        return Result.success(result);
    }

    @GetMapping("/definition/{processDefinitionId}")
    @Operation(summary = "获取流程定义详情")
    @PreAuthorize("@ss.hasPermission('system:workflow:query')")
    @OperationLog(module = "工作流", type = OperationType.QUERY)
    public Result<Map<String, Object>> getProcessDefinition(@PathVariable String processDefinitionId) {
        Map<String, Object> result = workflowService.getProcessDefinition(processDefinitionId);
        return Result.success(result);
    }

    @DeleteMapping("/definition/{deploymentId}")
    @Operation(summary = "删除流程定义")
    @PreAuthorize("@ss.hasPermission('system:workflow:delete')")
    @OperationLog(module = "工作流", type = OperationType.DELETE)
    public Result<Void> deleteProcessDefinition(@PathVariable String deploymentId) {
        workflowService.deleteProcessDefinition(deploymentId);
        return Result.success();
    }

    @GetMapping("/definition/bpmn/{processDefinitionId}")
    @Operation(summary = "获取 BPMN 流程定义 XML")
    @PreAuthorize("@ss.hasPermission('system:workflow:query')")
    @OperationLog(module = "工作流", type = OperationType.QUERY)
    public Result<Map<String, String>> getProcessDefinitionBpmn(@PathVariable String processDefinitionId) {
        String bpmnXml = workflowService.getProcessDefinitionBpmn(processDefinitionId);
        Map<String, String> result = new HashMap<>();
        result.put("bpmnXml", bpmnXml);
        return Result.success(result);
    }

    @GetMapping("/instance/list")
    @Operation(summary = "获取运行中的流程实例列表")
    @PreAuthorize("@ss.hasPermission('system:workflow:query')")
    @OperationLog(module = "工作流", type = OperationType.QUERY)
    public Result<List<Map<String, Object>>> getRunningProcessInstances(
            @RequestParam(required = false) String processDefinitionKey,
            @RequestParam(required = false) String businessKey) {
        List<Map<String, Object>> result = workflowService.getRunningProcessInstances(processDefinitionKey, businessKey);
        return Result.success(result);
    }

    @GetMapping("/instance/{processInstanceId}")
    @Operation(summary = "获取流程实例详情")
    @PreAuthorize("@ss.hasPermission('system:workflow:query')")
    @OperationLog(module = "工作流", type = OperationType.QUERY)
    public Result<Map<String, Object>> getProcessInstance(@PathVariable String processInstanceId) {
        Map<String, Object> result = workflowService.getProcessInstance(processInstanceId);
        return Result.success(result);
    }

    @GetMapping("/instance/{processInstanceId}/history")
    @Operation(summary = "获取流程历史活动轨迹")
    @PreAuthorize("@ss.hasPermission('system:workflow:query')")
    @OperationLog(module = "工作流", type = OperationType.QUERY)
    public Result<List<Map<String, Object>>> getProcessInstanceHistory(@PathVariable String processInstanceId) {
        List<Map<String, Object>> result = workflowService.getProcessInstanceHistory(processInstanceId);
        return Result.success(result);
    }

    @GetMapping("/stats")
    @Operation(summary = "获取流程实例统计信息")
    @PreAuthorize("@ss.hasPermission('system:workflow:query')")
    @OperationLog(module = "工作流", type = OperationType.QUERY)
    public Result<Map<String, Object>> getProcessInstanceStats() {
        Map<String, Object> result = workflowService.getProcessInstanceStats();
        return Result.success(result);
    }

    @PostMapping("/form/config")
    @Operation(summary = "保存表单配置")
    @PreAuthorize("@ss.hasPermission('system:workflow:save')")
    @OperationLog(module = "工作流表单", type = OperationType.INSERT)
    public Result<Void> saveFormConfig(@RequestBody Map<String, Object> config) {
        workflowService.saveFormConfig(config);
        return Result.success();
    }

    @GetMapping("/form/start/{processKey}")
    @Operation(summary = "获取启动表单")
    @PreAuthorize("@ss.hasPermission('system:workflow:query')")
    @OperationLog(module = "工作流表单", type = OperationType.QUERY)
    public Result<Map<String, Object>> getStartForm(@PathVariable String processKey) {
        Map<String, Object> form = workflowService.getStartForm(processKey);
        return Result.success(form);
    }

    @GetMapping("/form/task/{taskDefinitionKey}")
    @Operation(summary = "获取任务表单")
    @PreAuthorize("@ss.hasPermission('system:workflow:query')")
    @OperationLog(module = "工作流表单", type = OperationType.QUERY)
    public Result<Map<String, Object>> getTaskForm(@PathVariable String taskDefinitionKey) {
        Map<String, Object> form = workflowService.getTaskForm(taskDefinitionKey);
        return Result.success(form);
    }
}
