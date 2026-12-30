package com.micro.platform.system.workorder.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.annotation.DataScope;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.util.SecurityUtil;
import com.micro.platform.system.entity.SysUser;
import com.micro.platform.system.mapper.SysUserMapper;
import com.micro.platform.system.workorder.entity.MaintWorkOrder;
import com.micro.platform.system.workorder.mapper.MaintWorkOrderMapper;
import com.micro.platform.system.workorder.service.MaintWorkOrderEventService;
import com.micro.platform.system.workorder.service.MaintWorkOrderService;
import com.micro.platform.system.workorder.service.WorkOrderAccess;
import com.micro.platform.system.workorder.service.WorkOrderNotifier;
import org.flowable.common.engine.api.FlowableObjectNotFoundException;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class MaintWorkOrderServiceImpl extends ServiceImpl<MaintWorkOrderMapper, MaintWorkOrder>
        implements MaintWorkOrderService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String PROCESS_KEY = "maintWorkOrder";

    private final SysUserMapper userMapper;
    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final MaintWorkOrderEventService eventService;
    private final WorkOrderNotifier notifier;
    private final WorkOrderAccess access;

    public MaintWorkOrderServiceImpl(SysUserMapper userMapper,
                                     RuntimeService runtimeService,
                                     TaskService taskService,
                                     MaintWorkOrderEventService eventService,
                                     WorkOrderNotifier notifier,
                                     WorkOrderAccess access) {
        this.userMapper = userMapper;
        this.runtimeService = runtimeService;
        this.taskService = taskService;
        this.eventService = eventService;
        this.notifier = notifier;
        this.access = access;
    }

    @Override
    @DataScope(type = "maint_work_order", menuId = 3000L)
    public Page<MaintWorkOrder> selectWorkOrderPage(MaintWorkOrder query, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<MaintWorkOrder> wrapper = new LambdaQueryWrapper<>();
        if (query != null) {
            wrapper.like(StringUtils.hasText(query.getTitle()), MaintWorkOrder::getTitle, query.getTitle())
                    .like(StringUtils.hasText(query.getEquipmentName()), MaintWorkOrder::getEquipmentName,
                            query.getEquipmentName())
                    .eq(query.getStatus() != null, MaintWorkOrder::getStatus, query.getStatus())
                    .eq(query.getAssigneeId() != null, MaintWorkOrder::getAssigneeId, query.getAssigneeId());
        }
        access.applyVisibility(wrapper);
        wrapper.orderByDesc(MaintWorkOrder::getCreateTime);
        return baseMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    @DataScope(type = "maint_work_order", menuId = 3000L)
    public MaintWorkOrder getVisibleWorkOrder(Long workOrderId) {
        MaintWorkOrder order = getById(workOrderId);
        access.assertCanView(order);
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MaintWorkOrder createWorkOrder(MaintWorkOrder order) {
        Long userId = SecurityUtil.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "登录状态失效");
        }
        if (!StringUtils.hasText(order.getTitle())) {
            throw new BusinessException("工单标题不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        order.setWorkOrderId(null);
        order.setOrderNo("WO" + now.format(NO_FORMAT) + ThreadLocalRandom.current().nextInt(1000, 9999));
        order.setStatus(MaintWorkOrder.STATUS_PENDING_ASSIGN);
        order.setReporterId(userId);
        order.setReportTime(now);
        order.setCreateBy(userId);
        order.setCreateTime(now);
        order.setDeleted(0);
        save(order);

        Map<String, Object> variables = new HashMap<>();
        variables.put("workOrderId", order.getWorkOrderId());
        variables.put("orderTitle", order.getTitle());
        variables.put("reporterId", userId);
        ProcessInstance instance = runtimeService.startProcessInstanceByKey(
                PROCESS_KEY, String.valueOf(order.getWorkOrderId()), variables);
        order.setProcessInstanceId(instance.getProcessInstanceId());
        updateById(order);
        recordEvent(order, "CREATE", null, MaintWorkOrder.STATUS_PENDING_ASSIGN, "报修");
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assign(Long workOrderId, Long assigneeId) {
        if (assigneeId == null) {
            throw new BusinessException("维修人不能为空");
        }
        MaintWorkOrder order = require(workOrderId);
        requireStatus(order, MaintWorkOrder.STATUS_PENDING_ASSIGN, "只有待派工工单可以派工");
        if (order.getProcessInstanceId() == null) {
            assignStateMachine(order, assigneeId);
            return;
        }

        Task task = requireTask(order, "assignTask");
        Map<String, Object> variables = new HashMap<>();
        variables.put("assigneeId", assigneeId);
        taskService.complete(task.getId(), variables);

        Task repairTask = requireTask(order, "repairTask");
        taskService.setAssignee(repairTask.getId(), String.valueOf(assigneeId));

        order.setAssigneeId(assigneeId);
        order.setStatus(MaintWorkOrder.STATUS_ASSIGNED);
        order.setAssignTime(LocalDateTime.now());
        order.setUpdateBy(SecurityUtil.getUserId());
        updateById(order);
        recordEvent(order, "ASSIGN", MaintWorkOrder.STATUS_PENDING_ASSIGN, MaintWorkOrder.STATUS_ASSIGNED, "派工");
        notifier.notify(assigneeId, "WORKORDER_ASSIGN", templateVariables(order));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void start(Long workOrderId) {
        MaintWorkOrder order = require(workOrderId);
        requireStatus(order, MaintWorkOrder.STATUS_ASSIGNED, "只有已派工工单可以开始维修");
        requireOperator(order);

        order.setStatus(MaintWorkOrder.STATUS_IN_PROGRESS);
        order.setStartTime(LocalDateTime.now());
        order.setUpdateBy(SecurityUtil.getUserId());
        updateById(order);
        recordEvent(order, "START", MaintWorkOrder.STATUS_ASSIGNED, MaintWorkOrder.STATUS_IN_PROGRESS, "开始维修");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long workOrderId) {
        MaintWorkOrder order = require(workOrderId);
        requireStatus(order, MaintWorkOrder.STATUS_IN_PROGRESS, "只有维修中工单可以提交验收");
        requireOperator(order);

        if (order.getProcessInstanceId() != null) {
            Task task = requireTask(order, "repairTask");
            taskService.complete(task.getId());
        }
        order.setStatus(MaintWorkOrder.STATUS_PENDING_ACCEPT);
        order.setFinishTime(LocalDateTime.now());
        order.setUpdateBy(SecurityUtil.getUserId());
        updateById(order);
        recordEvent(order, "SUBMIT", MaintWorkOrder.STATUS_IN_PROGRESS, MaintWorkOrder.STATUS_PENDING_ACCEPT, "提交验收");
        notifier.notify(order.getReporterId(), "WORKORDER_SUBMIT", templateVariables(order));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void accept(Long workOrderId) {
        MaintWorkOrder order = require(workOrderId);
        requireStatus(order, MaintWorkOrder.STATUS_PENDING_ACCEPT, "只有待验收工单可以验收");

        if (order.getProcessInstanceId() != null) {
            Task task = requireTask(order, "acceptTask");
            taskService.complete(task.getId());
        }
        order.setStatus(MaintWorkOrder.STATUS_COMPLETED);
        order.setAcceptTime(LocalDateTime.now());
        order.setUpdateBy(SecurityUtil.getUserId());
        updateById(order);
        recordEvent(order, "ACCEPT", MaintWorkOrder.STATUS_PENDING_ACCEPT, MaintWorkOrder.STATUS_COMPLETED, "验收完成");
        notifier.notify(order.getAssigneeId(), "WORKORDER_ACCEPT", templateVariables(order));
        if (!java.util.Objects.equals(order.getAssigneeId(), order.getReporterId())) {
            notifier.notify(order.getReporterId(), "WORKORDER_ACCEPT", templateVariables(order));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long workOrderId) {
        MaintWorkOrder order = require(workOrderId);
        if (order.getStatus() == MaintWorkOrder.STATUS_COMPLETED
                || order.getStatus() == MaintWorkOrder.STATUS_CANCELLED) {
            throw new BusinessException("已完成或已取消工单不能取消");
        }
        if (order.getProcessInstanceId() != null) {
            try {
                runtimeService.deleteProcessInstance(order.getProcessInstanceId(), "用户取消工单");
            } catch (FlowableObjectNotFoundException ignored) {
                // Process already ended; keep the business status transition.
            }
        }
        Integer from = order.getStatus();
        order.setStatus(MaintWorkOrder.STATUS_CANCELLED);
        order.setUpdateBy(SecurityUtil.getUserId());
        updateById(order);
        recordEvent(order, "CANCEL", from, MaintWorkOrder.STATUS_CANCELLED, "取消工单");
    }

    @Override
    public List<Map<String, Object>> listAssignees() {
        List<SysUser> users = userMapper.selectAssignableUsers();
        List<Map<String, Object>> options = new ArrayList<>();
        for (SysUser user : users) {
            Map<String, Object> option = new LinkedHashMap<>();
            option.put("userId", user.getUserId());
            option.put("username", user.getUsername());
            option.put("nickname", user.getNickname());
            options.add(option);
        }
        return options;
    }

    @Override
    @DataScope(type = "maint_work_order", menuId = 3000L)
    public Map<String, Object> stats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", count(visibleQuery()));
        stats.put("pendingAssign", countByStatus(MaintWorkOrder.STATUS_PENDING_ASSIGN));
        stats.put("inProgress", countByStatus(MaintWorkOrder.STATUS_IN_PROGRESS));
        stats.put("pendingAccept", countByStatus(MaintWorkOrder.STATUS_PENDING_ACCEPT));
        stats.put("completed", countByStatus(MaintWorkOrder.STATUS_COMPLETED));
        return stats;
    }

    private void assignStateMachine(MaintWorkOrder order, Long assigneeId) {
        order.setAssigneeId(assigneeId);
        order.setStatus(MaintWorkOrder.STATUS_ASSIGNED);
        order.setAssignTime(LocalDateTime.now());
        order.setUpdateBy(SecurityUtil.getUserId());
        updateById(order);
    }

    private long countByStatus(int status) {
        return count(visibleQuery().eq(MaintWorkOrder::getStatus, status));
    }

    private LambdaQueryWrapper<MaintWorkOrder> visibleQuery() {
        LambdaQueryWrapper<MaintWorkOrder> wrapper = new LambdaQueryWrapper<>();
        access.applyVisibility(wrapper);
        return wrapper;
    }

    private MaintWorkOrder require(Long id) {
        MaintWorkOrder order = getById(id);
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        return order;
    }

    private void requireStatus(MaintWorkOrder order, int expected, String message) {
        if (order.getStatus() == null || order.getStatus() != expected) {
            throw new BusinessException(message);
        }
    }

    private Task requireTask(MaintWorkOrder order, String taskDefinitionKey) {
        Task task = taskService.createTaskQuery()
                .processInstanceId(order.getProcessInstanceId())
                .taskDefinitionKey(taskDefinitionKey)
                .singleResult();
        if (task == null) {
            throw new BusinessException(409, "流程状态已变化，请刷新后重试");
        }
        return task;
    }

    private void requireOperator(MaintWorkOrder order) {
        Long userId = SecurityUtil.getUserId();
        if (userId == null) {
            return;
        }
        if (userId.equals(order.getAssigneeId())) {
            return;
        }
        if (isAdmin()) {
            return;
        }
        throw new BusinessException(403, "只能操作分配给自己的工单");
    }

    private boolean isAdmin() {
        try {
            return StpUtil.isLogin() && StpUtil.hasRole("admin");
        } catch (Exception e) {
            return false;
        }
    }

    private void recordEvent(MaintWorkOrder order, String type, Integer from, Integer to, String content) {
        try {
            eventService.record(order.getWorkOrderId(), type, from, to, content,
                    SecurityUtil.getUserId(), access.currentUserName());
        } catch (Exception ignored) {
            // Timeline must never block the business transition.
        }
    }

    private Map<String, Object> templateVariables(MaintWorkOrder order) {
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("workOrderId", order.getWorkOrderId());
        variables.put("orderNo", order.getOrderNo());
        variables.put("orderTitle", order.getTitle());
        variables.put("equipmentName", order.getEquipmentName());
        variables.put("location", order.getLocation());
        variables.put("priority", order.getPriority());
        variables.put("status", order.getStatus());
        return variables;
    }

}
