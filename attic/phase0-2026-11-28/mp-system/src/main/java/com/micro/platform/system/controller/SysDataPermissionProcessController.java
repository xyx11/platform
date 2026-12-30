package com.micro.platform.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.web.controller.BaseController;
import com.micro.platform.common.core.web.page.TableDataInfo;
import com.micro.platform.common.core.web.response.AjaxResult;
import com.micro.platform.system.dto.ProcessDefinitionResponse;
import com.micro.platform.system.entity.SysDataPermissionProcess;
import com.micro.platform.system.service.SysDataPermissionProcessService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据权限流程定义控制器
 */
@RestController
@RequestMapping("/system/data-permission-process")
public class SysDataPermissionProcessController extends BaseController {

    @Autowired
    private SysDataPermissionProcessService processService;

    /**
     * 分页查询流程定义
     */
    @PreAuthorize("@ss.hasPermi('system:process:list')")
    @GetMapping("/list")
    public TableDataInfo list(Page<SysDataPermissionProcess> page, String processName) {
        Page<SysDataPermissionProcess> result = processService.selectPage(page, processName);
        return getDataTable(result.getRecords(), result.getTotal());
    }

    /**
     * 获取所有流程定义
     */
    @PreAuthorize("@ss.hasPermi('system:process:list')")
    @GetMapping("/all")
    public AjaxResult getAllProcesses() {
        List<SysDataPermissionProcess> processes = processService.selectAllProcesses();
        return AjaxResult.success(processes);
    }

    /**
     * 获取流程定义详情
     */
    @PreAuthorize("@ss.hasPermi('system:process:query')")
    @GetMapping("/{id}")
    public AjaxResult getProcessDefinition(@PathVariable Long id) {
        ProcessDefinitionResponse response = processService.getProcessDefinition(id);
        if (response != null) {
            return AjaxResult.success(response);
        }
        return AjaxResult.error("流程定义不存在");
    }

    /**
     * 新增流程定义
     */
    @PreAuthorize("@ss.hasPermi('system:process:add')")
    @PostMapping
    public AjaxResult add(@RequestBody SysDataPermissionProcess process) {
        if (processService.validateProcessDefinition(process.getProcessDefinition())) {
            process.setStatus(1); // 默认启用
            processService.insert(process);
            return AjaxResult.success("创建成功");
        }
        return AjaxResult.error("流程定义格式不正确");
    }

    /**
     * 修改流程定义
     */
    @PreAuthorize("@ss.hasPermi('system:process:edit')")
    @PutMapping
    public AjaxResult edit(@RequestBody SysDataPermissionProcess process) {
        if (processService.validateProcessDefinition(process.getProcessDefinition())) {
            processService.updateById(process);
            return AjaxResult.success("更新成功");
        }
        return AjaxResult.error("流程定义格式不正确");
    }

    /**
     * 删除流程定义
     */
    @PreAuthorize("@ss.hasPermi('system:process:remove')")
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id) {
        processService.deleteById(id);
        return AjaxResult.success("删除成功");
    }

    /**
     * 启用/禁用流程定义
     */
    @PreAuthorize("@ss.hasPermi('system:process:edit')")
    @PostMapping("/changeStatus")
    public AjaxResult changeStatus(@RequestBody SysDataPermissionProcess process) {
        processService.updateById(process);
        return AjaxResult.success("状态更新成功");
    }
}