package com.micro.platform.system.workorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 设备维修工单。
 *
 * <p>v1 的垂直流程样板：报修 -> 派工 -> 维修 -> 提交验收 -> 验收完成。
 * 当前用显式状态机，后续可替换为 Flowable 流程。</p>
 */
@Data
@TableName("maint_work_order")
public class MaintWorkOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int STATUS_PENDING_ASSIGN = 0;
    public static final int STATUS_ASSIGNED = 1;
    public static final int STATUS_IN_PROGRESS = 2;
    public static final int STATUS_PENDING_ACCEPT = 3;
    public static final int STATUS_COMPLETED = 4;
    public static final int STATUS_CANCELLED = 5;

    @TableId(type = IdType.ASSIGN_ID)
    private Long workOrderId;

    private String orderNo;
    private String title;
    private String description;
    private String equipmentName;
    private String location;
    /** 1 低 2 普通 3 高 4 紧急 */
    private Integer priority;
    private Integer status;
    private Long reporterId;
    private Long assigneeId;
    private LocalDateTime reportTime;
    private LocalDateTime assignTime;
    private LocalDateTime startTime;
    private LocalDateTime finishTime;
    private LocalDateTime acceptTime;
    /** Flowable 流程实例 ID；旧状态机工单为 null */
    private String processInstanceId;
    private Long createBy;
    private LocalDateTime createTime;
    private Long updateBy;
    private LocalDateTime updateTime;
    private Integer deleted;
}
