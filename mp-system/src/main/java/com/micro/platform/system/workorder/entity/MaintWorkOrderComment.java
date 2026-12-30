package com.micro.platform.system.workorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("maint_work_order_comment")
public class MaintWorkOrderComment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long commentId;
    private Long workOrderId;
    private Long userId;
    private String userName;
    private String content;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
