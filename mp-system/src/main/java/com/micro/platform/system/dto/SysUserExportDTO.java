package com.micro.platform.system.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户导出白名单。不要把 SysUser 实体直接交给 EasyExcel：
 * JsonProperty.WRITE_ONLY 只约束 JSON，不会阻止 Excel 写出 password 等敏感字段。
 */
@Data
@NoArgsConstructor
public class SysUserExportDTO {
    private Long userId;
    private Long deptId;
    private String username;
    private String nickname;
    private Integer gender;
    private String email;
    private String phone;
    private Integer status;
    private LocalDateTime loginDate;
    private LocalDateTime createTime;
}
