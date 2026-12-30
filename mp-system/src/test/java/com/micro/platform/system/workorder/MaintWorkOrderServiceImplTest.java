package com.micro.platform.system.workorder;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.system.mapper.SysUserMapper;
import com.micro.platform.system.workorder.entity.MaintWorkOrder;
import com.micro.platform.system.workorder.mapper.MaintWorkOrderMapper;
import com.micro.platform.system.workorder.service.WorkOrderNotifier;
import com.micro.platform.system.workorder.service.MaintWorkOrderEventService;
import com.micro.platform.system.workorder.service.WorkOrderAccess;
import com.micro.platform.system.workorder.service.impl.MaintWorkOrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaintWorkOrderServiceImplTest {

    @Mock
    private MaintWorkOrderMapper workOrderMapper;

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private RuntimeService runtimeService;

    @Mock
    private TaskService taskService;

    @Mock
    private MaintWorkOrderEventService eventService;

    @Mock
    private WorkOrderNotifier notifier;

    @Mock
    private WorkOrderAccess access;

    private MaintWorkOrderServiceImpl service;

    @BeforeEach
    void setUp() throws Exception {
        service = new MaintWorkOrderServiceImpl(userMapper, runtimeService, taskService, eventService, notifier, access);
        Field field = ServiceImpl.class.getDeclaredField("baseMapper");
        field.setAccessible(true);
        field.set(service, workOrderMapper);
    }

    @Test
    void assignMovesPendingOrderToAssigned() {
        MaintWorkOrder order = order(0);
        when(workOrderMapper.selectById(1L)).thenReturn(order);

        service.assign(1L, 2L);

        assertEquals(MaintWorkOrder.STATUS_ASSIGNED, order.getStatus());
        assertEquals(2L, order.getAssigneeId());
        verify(workOrderMapper).updateById(order);
    }

    @Test
    void startMovesAssignedOrderToInProgress() {
        MaintWorkOrder order = order(1);
        when(workOrderMapper.selectById(1L)).thenReturn(order);

        service.start(1L);

        assertEquals(MaintWorkOrder.STATUS_IN_PROGRESS, order.getStatus());
        verify(workOrderMapper).updateById(order);
    }

    @Test
    void assignRejectsWrongStatus() {
        MaintWorkOrder order = order(2);
        when(workOrderMapper.selectById(1L)).thenReturn(order);

        assertThrows(BusinessException.class, () -> service.assign(1L, 2L));
    }

    private MaintWorkOrder order(int status) {
        MaintWorkOrder order = new MaintWorkOrder();
        order.setWorkOrderId(1L);
        order.setStatus(status);
        return order;
    }
}
