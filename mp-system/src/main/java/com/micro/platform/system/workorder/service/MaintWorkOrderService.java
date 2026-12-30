package com.micro.platform.system.workorder.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.micro.platform.system.workorder.entity.MaintWorkOrder;

import java.util.List;
import java.util.Map;

public interface MaintWorkOrderService extends IService<MaintWorkOrder> {

    Page<MaintWorkOrder> selectWorkOrderPage(MaintWorkOrder query, Integer pageNum, Integer pageSize);

    /** 返回当前用户可见的工单详情；不存在或无权限时抛出业务异常。 */
    MaintWorkOrder getVisibleWorkOrder(Long workOrderId);

    MaintWorkOrder createWorkOrder(MaintWorkOrder order);

    void assign(Long workOrderId, Long assigneeId);

    void start(Long workOrderId);

    void submit(Long workOrderId);

    void accept(Long workOrderId);

    void cancel(Long workOrderId);

    Map<String, Object> stats();

    List<Map<String, Object>> listAssignees();
}
