package com.micro.platform.common.core.aspect;

import com.micro.platform.common.core.annotation.DataScope;
import com.micro.platform.common.core.entity.LoginUser;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.service.IDataScopeService;
import com.micro.platform.common.core.util.SecurityUtil;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 数据权限切面
 * 用于在方法执行前应用数据权限过滤规则
 */
@Aspect
@Component
public class DataScopeAspect {

    private static final Logger logger = LoggerFactory.getLogger(DataScopeAspect.class);

    private final IDataScopeService dataScopeService;

    public DataScopeAspect(IDataScopeService dataScopeService) {
        this.dataScopeService = dataScopeService;
    }

    /**
     * 应用数据权限过滤的环绕通知
     * @param joinPoint 连接点
     * @return 方法执行结果
     * @throws Throwable 异常
     */
    @Around("@annotation(com.micro.platform.common.core.annotation.DataScope)")
    public Object applyDataScope(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            LoginUser loginUser = SecurityUtil.getLoginUser();
            if (loginUser == null) {
                // 定时任务/内部调用等场景没有登录上下文；HTTP 入口仍由 Sa-Token 鉴权保护。
                return joinPoint.proceed();
            }

            Object[] args = joinPoint.getArgs();
            DataScope annotation = methodAnnotation(joinPoint);
            if (annotation == null) {
                return joinPoint.proceed(args);
            }
            String tableName = annotation.type().trim();
            if (StringUtils.isBlank(tableName)) {
                throw new IllegalStateException("@DataScope 必须通过 type 指定目标表名");
            }
            long menuId = annotation.menuId();
            if (menuId <= 0) {
                throw new IllegalStateException("@DataScope 必须通过 menuId 指定真实菜单 ID");
            }

            // 登录时的 roleIds 只是会话快照：角色停用或恢复后可能与数据库不一致。
            // 数据权限在这里查询当前启用角色，避免角色停用后仍使用旧快照，或恢复角色
            // 后旧会话因为快照为空而被误拒。
            List<Long> roleIds = dataScopeService.getActiveRoleIdsByUserId(loginUser.getUserId());
            if (roleIds == null || roleIds.isEmpty()) {
                // 用户已登录但没有角色时，不能把数据范围放宽为“全部”。
                // 不要注入 1=0：Druid Wall 会拦截“恒假条件”并变成 HTTP 500。
                // 无角色的会话（例如角色被禁用后重新登录）应明确返回 403。
                throw new BusinessException(403, "当前用户没有角色，无法访问数据");
            }

            // 多角色取并集：任一角色授予的规则都可以命中，避免越权或遗漏。
            // 同一角色内部仍按 AND 组合其多条表达式；不同角色之间使用 OR。
            List<String> roleConditions = new ArrayList<>();
            for (Long roleId : roleIds) {
                List<Map<String, Object>> roleRules = dataScopeService.getDataPermissionRules(roleId, menuId);
                if (roleRules == null || roleRules.isEmpty()) {
                    continue;
                }
                String roleCondition = toSqlCondition(
                        dataScopeService.generateSqlWhereCondition(roleRules, tableName));
                if (StringUtils.isNotBlank(roleCondition)) {
                    roleConditions.add("(" + roleCondition + ")");
                }
            }

            if (roleConditions.isEmpty()) {
                return joinPoint.proceed(args);
            }
            String condition = String.join(" OR ", roleConditions);

            DataScopeContext.push(tableName, condition);
            try {
                logger.debug("Applying data scope condition for table {}: {}", tableName, condition);
                return joinPoint.proceed(args);
            } finally {
                DataScopeContext.pop();
            }
        } catch (BusinessException e) {
            // The target method uses business exceptions for normal authorization
            // decisions (for example, 403/404 from a visibility check). Those are
            // expected outcomes, not a failure to apply the data scope.
            throw e;
        } catch (Exception e) {
            logger.error("Error applying data scope", e);
            throw e;
        }
    }

    private String toSqlCondition(String whereCondition) {
        if (StringUtils.isBlank(whereCondition)) {
            return "";
        }
        String condition = whereCondition.trim();
        if (condition.regionMatches(true, 0, "WHERE ", 0, 6)) {
            condition = condition.substring(6).trim();
        }
        return condition;
    }

    private DataScope methodAnnotation(ProceedingJoinPoint joinPoint) {
        return ((MethodSignature) joinPoint.getSignature()).getMethod().getAnnotation(DataScope.class);
    }

}
