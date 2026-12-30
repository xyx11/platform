package com.micro.platform.system.workorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.micro.platform.system.workorder.entity.MaintWorkOrderEvent;
import com.micro.platform.system.workorder.mapper.MaintWorkOrderEventMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MaintWorkOrderEventService extends ServiceImpl<MaintWorkOrderEventMapper, MaintWorkOrderEvent> {

    public void record(Long workOrderId, String eventType, Integer fromStatus, Integer toStatus,
                       String content, Long operatorId, String operatorName) {
        MaintWorkOrderEvent event = new MaintWorkOrderEvent();
        event.setWorkOrderId(workOrderId);
        event.setEventType(eventType);
        event.setFromStatus(fromStatus);
        event.setToStatus(toStatus);
        event.setContent(content);
        event.setOperatorId(operatorId);
        event.setOperatorName(operatorName);
        event.setCreateTime(LocalDateTime.now());
        save(event);
    }

    public List<MaintWorkOrderEvent> listByWorkOrder(Long workOrderId) {
        return list(new LambdaQueryWrapper<MaintWorkOrderEvent>()
                .eq(MaintWorkOrderEvent::getWorkOrderId, workOrderId)
                .orderByAsc(MaintWorkOrderEvent::getCreateTime));
    }
}
