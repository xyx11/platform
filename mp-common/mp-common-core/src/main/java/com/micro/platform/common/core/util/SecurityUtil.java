package com.micro.platform.common.core.util;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.SaLoginModel;
import cn.dev33.satoken.stp.StpUtil;
import com.micro.platform.common.core.entity.LoginUser;

/**
 * 安全工具类
 */
public class SecurityUtil {

    /**
     * 登录
     */
    public static void login(Long userId) {
        StpUtil.login(userId);
    }

    /**
     * 登录（带超时）
     */
    public static void login(Long userId, long timeout) {
        StpUtil.login(userId, timeout);
    }

    /**
     * 登录（带配置）
     */
    public static void login(Long userId, SaLoginModel saLoginModel) {
        StpUtil.login(userId, saLoginModel);
    }

    /**
     * 注销
     */
    public static void logout() {
        StpUtil.logout();
    }

    /**
     * 判断是否已登录
     */
    public static boolean isLogin() {
        return StpUtil.isLogin();
    }

    /**
     * 获取当前登录用户 ID
     */
    public static Long getUserId() {
        try {
            if (!StpUtil.isLogin()) {
                return null;
            }
            Object id = StpUtil.getLoginId();
            return id == null ? null : Long.valueOf(id.toString());
        } catch (Exception e) {
            // 定时任务/异步线程等没有 Sa-Token 请求上下文时，按未登录处理。
            return null;
        }
    }

    /**
     * 获取当前登录用户信息
     */
    public static LoginUser getLoginUser() {
        try {
            if (!StpUtil.isLogin()) {
                return null;
            }
            SaSession session = StpUtil.getSession();
            return (LoginUser) session.get("loginUser");
        } catch (Exception e) {
            // 定时任务/异步线程等没有 Sa-Token 请求上下文时，按未登录处理。
            return null;
        }
    }

    /**
     * 设置登录用户信息
     */
    public static void setLoginUser(LoginUser loginUser) {
        SaSession session = StpUtil.getSession();
        session.set("loginUser", loginUser);
    }

    /**
     * 获取当前登录用户名
     */
    public static String getUsername() {
        LoginUser loginUser = getLoginUser();
        return loginUser == null ? null : loginUser.getUsername();
    }

    /**
     * 检查是否有权限。
     *
     * <p>权限必须以 Sa-Token 的实时查询结果为准，不能读取 {@link LoginUser} 中登录时的
     * 权限快照；否则角色或菜单停用后，依赖这里的服务层归属校验仍会继续放行。</p>
     */
    public static boolean hasPermission(String permission) {
        if (permission == null || getLoginUser() == null) {
            return false;
        }
        try {
            return StpUtil.hasPermission(permission);
        } catch (Exception e) {
            // 无请求上下文（定时任务/异步线程）按无权限处理。
            return false;
        }
    }

    /**
     * 检查是否有任意一个权限
     */
    public static boolean hasAnyPermission(String... permissions) {
        if (permissions == null || getLoginUser() == null) {
            return false;
        }
        for (String permission : permissions) {
            if (hasPermission(permission)) {
                return true;
            }
        }
        return false;
    }
}
