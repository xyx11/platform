package com.micro.platform.system.workorder.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.micro.platform.common.core.entity.LoginUser;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.util.SecurityUtil;
import com.micro.platform.system.workorder.entity.MaintWorkOrder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 工单可见性/操作权限判断。
 */
@Component
public class WorkOrderAccess {

    public Long userId() {
        return SecurityUtil.getUserId();
    }

    public boolean canViewAll() {
        List<String> roles = roles();
        return roles.contains("admin") || roles.contains("maintenance_manager");
    }

    public boolean isAdmin() {
        return roles().contains("admin");
    }

    public boolean isManager() {
        List<String> roles = roles();
        return roles.contains("admin") || roles.contains("maintenance_manager");
    }

    public boolean hasPermission(String permission) {
        try {
            return StpUtil.hasPermission(permission);
        } catch (Exception e) {
            return false;
        }
    }

    public String currentUserName() {
        try {
            LoginUser user = SecurityUtil.getLoginUser();
            if (user != null) {
                return user.getNickname() != null ? user.getNickname() : user.getUsername();
            }
        } catch (Exception ignored) {
            // no request context (async/unit test)
        }
        return "system";
    }

    public void applyVisibility(LambdaQueryWrapper<MaintWorkOrder> wrapper) {
        if (canViewAll()) {
            return;
        }
        Long userId = userId();
        if (userId == null) {
            wrapper.apply("1 = 0");
            return;
        }
        wrapper.and(q -> q.eq(MaintWorkOrder::getReporterId, userId)
                .or()
                .eq(MaintWorkOrder::getAssigneeId, userId));
    }

    public void assertCanView(MaintWorkOrder order) {
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        if (canViewAll()) {
            return;
        }
        Long userId = userId();
        if (userId != null && (userId.equals(order.getReporterId()) || userId.equals(order.getAssigneeId()))) {
            return;
        }
        throw new BusinessException(403, "无权查看该工单");
    }

    private List<String> roles() {
        try {
            return StpUtil.getRoleList();
        } catch (Exception e) {
            return List.of();
        }
    }
}
