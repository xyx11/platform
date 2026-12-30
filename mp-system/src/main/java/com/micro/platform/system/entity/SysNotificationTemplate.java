package com.micro.platform.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 通知模板。标题/内容中的 {@code ${var}} 在发送时按业务变量渲染。
 */
@Data
@NoArgsConstructor
@TableName("sys_notification_template")
public class SysNotificationTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long templateId;

    /** 模板编码，如 WORKORDER_ASSIGN */
    private String templateCode;

    private String templateName;

    private String titleTemplate;

    private String contentTemplate;

    /** 渠道，逗号分隔：INAPP,EMAIL */
    private String channels;

    /** 0 停用 1 启用 */
    private Integer enabled;

    private String remark;

    private Long createBy;

    private LocalDateTime createTime;

    private Long updateBy;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;

    public boolean supports(String channel) {
        if (channels == null || channel == null) {
            return false;
        }
        for (String item : channels.split(",")) {
            if (item.trim().equalsIgnoreCase(channel)) {
                return true;
            }
        }
        return false;
    }
}
