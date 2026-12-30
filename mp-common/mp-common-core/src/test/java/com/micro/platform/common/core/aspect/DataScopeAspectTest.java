package com.micro.platform.common.core.aspect;

import com.micro.platform.common.core.annotation.DataScope;
import com.micro.platform.common.core.entity.LoginUser;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.service.IDataScopeService;
import com.micro.platform.common.core.util.SecurityUtil;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.slf4j.LoggerFactory;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DataScopeAspectTest {

    @Test
    void withoutLoginSkipsRuleLookupAndStillProceeds() {
        IDataScopeService service = mock(IDataScopeService.class);
        DataScopedTarget proxy = proxy(service, new DataScopedTarget());

        try (MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::getLoginUser).thenReturn(null);
            assertNull(proxy.apply());
        }

        verifyNoInteractions(service);
        assertNull(DataScopeContext.conditionFor("sys_user"));
    }

    @Test
    void unionsRulesFromEveryAssignedRoleAndPushesTheFilter() {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(1L);
        loginUser.setRoleIds(List.of(10L, 20L));
        IDataScopeService service = mock(IDataScopeService.class);
        when(service.getActiveRoleIdsByUserId(1L)).thenReturn(List.of(10L, 20L));
        when(service.getDataPermissionRules(10L, 3000L)).thenReturn(List.of(Map.of("ruleExpression", "dept_id = 1")));
        when(service.getDataPermissionRules(20L, 3000L)).thenReturn(List.of(Map.of("ruleExpression", "user_id = 1")));
        when(service.generateSqlWhereCondition(anyList(), anyString()))
                .thenReturn("WHERE (dept_id = 1)", "WHERE (user_id = 1)");
        DataScopedTarget proxy = proxy(service, new DataScopedTarget());

        try (MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::getLoginUser).thenReturn(loginUser);
            assertEquals("((dept_id = 1)) OR ((user_id = 1))", proxy.apply());
        }

        verify(service).getDataPermissionRules(10L, 3000L);
        verify(service).getDataPermissionRules(20L, 3000L);
        verify(service, times(2)).generateSqlWhereCondition(anyList(), anyString());
        assertNull(DataScopeContext.conditionFor("sys_user"));
    }

    @Test
    void loggedInUserWithoutRolesIsDeniedInsteadOfSeeingAllRows() {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(1L);
        loginUser.setRoleIds(List.of());
        IDataScopeService service = mock(IDataScopeService.class);
        when(service.getActiveRoleIdsByUserId(1L)).thenReturn(List.of());
        DataScopedTarget proxy = proxy(service, new DataScopedTarget());

        try (MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::getLoginUser).thenReturn(loginUser);
            BusinessException error = assertThrows(BusinessException.class, proxy::apply);
            assertEquals(403, error.getCode());
            assertTrue(error.getMessage().contains("没有角色"));
        }

        verify(service).getActiveRoleIdsByUserId(1L);
        verify(service, never()).getDataPermissionRules(anyLong(), anyLong());
        assertNull(DataScopeContext.conditionFor("sys_user"));
    }

    @Test
    void exceptionInsideTargetStillClearsThreadContext() {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(1L);
        loginUser.setRoleIds(List.of(10L));
        IDataScopeService service = mock(IDataScopeService.class);
        when(service.getActiveRoleIdsByUserId(1L)).thenReturn(List.of(10L));
        when(service.getDataPermissionRules(10L, 3000L)).thenReturn(List.of(Map.of("ruleExpression", "dept_id = 1")));
        when(service.generateSqlWhereCondition(anyList(), anyString())).thenReturn("WHERE dept_id = 1");
        DataScopedTarget proxy = proxy(service, new DataScopedTarget());

        try (MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::getLoginUser).thenReturn(loginUser);
            assertThrows(IllegalStateException.class, proxy::failure);
        }

        assertNull(DataScopeContext.conditionFor("sys_user"));
    }

    @Test
    void businessExceptionInsideTargetIsNotLoggedAsDataScopeFailure() {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(1L);
        loginUser.setRoleIds(List.of(10L));
        IDataScopeService service = mock(IDataScopeService.class);
        when(service.getActiveRoleIdsByUserId(1L)).thenReturn(List.of(10L));
        when(service.getDataPermissionRules(10L, 3000L)).thenReturn(List.of(Map.of("ruleExpression", "dept_id = 1")));
        when(service.generateSqlWhereCondition(anyList(), anyString())).thenReturn("WHERE dept_id = 1");
        DataScopedTarget proxy = proxy(service, new DataScopedTarget());
        Logger logger = (Logger) LoggerFactory.getLogger(DataScopeAspect.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            try (MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class)) {
                security.when(SecurityUtil::getLoginUser).thenReturn(loginUser);
                BusinessException error = assertThrows(BusinessException.class, proxy::businessFailure);
                assertEquals(403, error.getCode());
            }
        } finally {
            logger.detachAppender(appender);
        }

        assertTrue(appender.list.stream().noneMatch(event -> event.getLevel() == Level.ERROR),
                "expected business denial must not be logged as a data scope failure");
        assertNull(DataScopeContext.conditionFor("sys_user"));
    }

    @Test
    void annotationWithoutRealTableAndMenuIsRejectedInsteadOfSilentlySkipping() {
        LoginUser loginUser = new LoginUser();
        loginUser.setRoleIds(List.of(10L));
        IDataScopeService service = mock(IDataScopeService.class);
        DataScopeAspect aspect = new DataScopeAspect(service);
        AspectJProxyFactory factory = new AspectJProxyFactory(new IncompleteTarget());
        factory.addAspect(aspect);
        IncompleteTarget proxy = factory.getProxy();

        try (MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::getLoginUser).thenReturn(loginUser);
            assertThrows(IllegalStateException.class, proxy::apply);
        }

        verifyNoInteractions(service);
        assertNull(DataScopeContext.conditionFor("sys_user"));
    }

    @Test
    void activeRoleLookupWinsOverStaleSessionSnapshot() {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(1L);
        loginUser.setRoleIds(List.of(99L)); // stale snapshot from an old login
        IDataScopeService service = mock(IDataScopeService.class);
        when(service.getActiveRoleIdsByUserId(1L)).thenReturn(List.of(10L));
        when(service.getDataPermissionRules(10L, 3000L))
                .thenReturn(List.of(Map.of("ruleExpression", "dept_id = 1")));
        when(service.generateSqlWhereCondition(anyList(), anyString())).thenReturn("WHERE dept_id = 1");
        DataScopedTarget proxy = proxy(service, new DataScopedTarget());

        try (MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::getLoginUser).thenReturn(loginUser);
            assertEquals("(dept_id = 1)", proxy.apply());
        }

        verify(service).getActiveRoleIdsByUserId(1L);
        verify(service, never()).getDataPermissionRules(99L, 3000L);
        verify(service).getDataPermissionRules(10L, 3000L);
    }

    @Test
    void staleNonEmptySessionRoleIdsCannotBypassActiveRoleEmpty() {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(1L);
        loginUser.setRoleIds(List.of(10L));
        IDataScopeService service = mock(IDataScopeService.class);
        when(service.getActiveRoleIdsByUserId(1L)).thenReturn(List.of());
        DataScopedTarget proxy = proxy(service, new DataScopedTarget());

        try (MockedStatic<SecurityUtil> security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::getLoginUser).thenReturn(loginUser);
            BusinessException error = assertThrows(BusinessException.class, proxy::apply);
            assertEquals(403, error.getCode());
        }

        verify(service, never()).getDataPermissionRules(anyLong(), anyLong());
        assertNull(DataScopeContext.conditionFor("sys_user"));
    }

    private static DataScopedTarget proxy(IDataScopeService service, DataScopedTarget target) {
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new DataScopeAspect(service));
        return factory.getProxy();
    }

    static class DataScopedTarget {

        @DataScope(type = "sys_user", menuId = 3000L)
        public String apply() {
            return DataScopeContext.conditionFor("sys_user");
        }

        @DataScope(type = "sys_user", menuId = 3000L)
        public String failure() {
            throw new IllegalStateException("expected business failure");
        }

        @DataScope(type = "sys_user", menuId = 3000L)
        public String businessFailure() {
            throw new BusinessException(403, "无权查看该工单");
        }
    }

    static class IncompleteTarget {

        @DataScope
        public String apply() {
            return "should not run";
        }
    }
}
