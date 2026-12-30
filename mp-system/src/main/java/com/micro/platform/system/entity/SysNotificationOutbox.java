package com.micro.platform.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 通知出箱。外部渠道（当前为邮件）先落库，再由调度器认领并重试。
 */
@Data
@NoArgsConstructor
@TableName("sys_notification_outbox")
public class SysNotificationOutbox implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_SENDING = "SENDING";
    public static final String STATUS_SENT = "SENT";
    public static final String STATUS_FAILED = "FAILED";

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String channel;

    private String templateCode;

    private String recipient;

    private String subject;

    private String content;

    private String status;

    private Integer retryCount;

    private Integer maxRetry;

    private LocalDateTime nextRetryTime;

    private String lastError;

    private String bizType;

    private String bizId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
