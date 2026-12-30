package com.micro.platform.system.workorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("maint_work_order_attachment")
public class MaintWorkOrderAttachment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long attachmentId;
    private Long workOrderId;
    private Long fileId;
    private String originalName;
    private String fileName;
    private Long fileSize;
    private String fileType;
    private Long uploadUserId;
    private String uploadUserName;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
