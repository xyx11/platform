package com.micro.platform.system.config;

import cn.dev33.satoken.stp.StpInterface;
import com.micro.platform.system.mapper.SysUserMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Sa-Token 权限/角色提供者。
 *
 * <p>登录只负责建立会话；真正的权限在每次注解校验时从这里读取，
 * 避免把权限列表塞进 token 或前端。</p>
 */
@Component
public class StpInterfaceImpl implements StpInterface {

    private static final String ADMIN_ROLE = "admin";

    private final SysUserMapper userMapper;

    public StpInterfaceImpl(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        Long userId = toUserId(loginId);
        if (userId == null) {
            return List.of();
        }
        // 内置管理员直接放行全部权限，普通用户按 role -> menu 查。
        if (getRoleList(loginId, loginType).contains(ADMIN_ROLE)) {
            return List.of("*");
        }
        List<String> permissions = userMapper.selectPermissionsByUserId(userId);
        return permissions == null ? List.of() : new ArrayList<>(permissions);
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        Long userId = toUserId(loginId);
        if (userId == null) {
            return List.of();
        }
        List<String> roles = userMapper.selectRoleCodesByUserId(userId);
        return roles == null ? List.of() : new ArrayList<>(roles);
    }

    private Long toUserId(Object loginId) {
        if (loginId == null) {
            return null;
        }
        if (loginId instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.valueOf(loginId.toString());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
