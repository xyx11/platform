package com.micro.platform.auth.mfa;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@TableName("sys_user_mfa")
public class SysUserMfa implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.INPUT)
    private Long userId;

    /** AES-GCM 加密后的 Base32 secret。 */
    private String secret;

    /** 0 待确认 1 已启用。 */
    private Integer enabled;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
