package com.micro.platform.system.service;

import com.micro.platform.common.core.util.DataScopeUtil;
import com.micro.platform.system.entity.SysDataPermissionRule;
import com.micro.platform.system.mapper.SysDataPermissionRuleMapper;
import com.micro.platform.system.mapper.SysRoleMapper;
import com.micro.platform.system.service.impl.DataScopeServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataScopeServiceTest {

    @Mock
    private SysDataPermissionRuleMapper ruleMapper;

    @Mock
    private SysRoleMapper roleMapper;

    @InjectMocks
    private DataScopeServiceImpl dataScopeService;

    @Test
    void evaluatesSpelVariablesFromContext() {
        Map<String, Object> context = DataScopeUtil.buildSpelContext(1L, 10L, new Long[]{1L, 2L});

        assertTrue(dataScopeService.evaluateSpelExpression("#userId == 1", context));
        assertTrue(dataScopeService.evaluateSpelExpression("#deptId == 10", context));
        assertTrue(dataScopeService.evaluateSpelExpression("", context));
        assertTrue(dataScopeService.evaluateSpelExpression(null, context));
    }

    @Test
    void invalidOrDangerousExpressionIsRejectedSafely() {
        assertFalse(dataScopeService.evaluateSpelExpression("not a valid expression (", Map.of()));
        assertFalse(dataScopeService.evaluateSpelExpression(
                "T(java.lang.Runtime).getRuntime().availableProcessors() > 0", Map.of()));
    }

    @Test
    void rulesComeFromDatabaseByRoleAndMenu() {
        SysDataPermissionRule rule = new SysDataPermissionRule();
        rule.setId(7L);
        rule.setRoleId(10L);
        rule.setMenuId(20L);
        rule.setTableName("sys_user");
        rule.setPermissionType(1);
        rule.setRuleExpression("#deptId == 10");
        rule.setRemark("仅本部门");
        when(ruleMapper.selectByRoleAndMenu(10L, 20L)).thenReturn(List.of(rule));

        List<Map<String, Object>> rules = dataScopeService.getDataPermissionRules(10L, 20L);

        assertEquals(1, rules.size());
        assertEquals("#deptId == 10", rules.get(0).get("ruleExpression"));
        assertEquals("sys_user", rules.get(0).get("tableName"));
        assertEquals("仅本部门", rules.get(0).get("description"));
        verify(ruleMapper).selectByRoleAndMenu(10L, 20L);
    }

    @Test
    void nullLookupKeysDoNotQueryDatabase() {
        assertTrue(dataScopeService.getDataPermissionRules(null, 20L).isEmpty());
        assertTrue(dataScopeService.getDataPermissionRules(10L, null).isEmpty());
    }

    @Test
    void activeRoleIdsAreReadFromDatabaseAndNullUserIdIsHandled() {
        when(roleMapper.selectActiveRoleIdsByUserId(1L)).thenReturn(List.of(10L, 20L));
        assertEquals(List.of(10L, 20L), dataScopeService.getActiveRoleIdsByUserId(1L));
        assertTrue(dataScopeService.getActiveRoleIdsByUserId(null).isEmpty());
        verify(roleMapper).selectActiveRoleIdsByUserId(1L);
    }

    @Test
    void emptyRulesDoNotGenerateWhereCondition() {
        assertEquals("", dataScopeService.generateSqlWhereCondition(List.of(), "sys_user"));
        assertEquals("WHERE (dept_id = 10)", dataScopeService.generateSqlWhereCondition(
                List.of(Map.of("ruleExpression", "dept_id = 10")), "sys_user"));
    }

    @Test
    void generatedWhereConditionOnlyUsesRowRulesForRequestedTable() {
        Map<String, Object> userRule = Map.of(
                "tableName", "sys_user", "permissionType", 1, "ruleExpression", "dept_id = 10");
        Map<String, Object> deptRule = Map.of(
                "tableName", "sys_dept", "permissionType", 1, "ruleExpression", "id = 7");
        Map<String, Object> columnRule = Map.of(
                "tableName", "sys_user", "permissionType", 2, "ruleExpression", "phone IS NOT NULL");

        assertEquals("WHERE (dept_id = 10)", dataScopeService.generateSqlWhereCondition(
                List.of(userRule, deptRule, columnRule), "sys_user"));
        assertEquals("WHERE (id = 7)", dataScopeService.generateSqlWhereCondition(
                List.of(userRule, deptRule), "sys_dept"));
        // 无法确定目标表时保留旧行为，供现有 aspect 日志输出使用。
        assertEquals("WHERE (dept_id = 10)", dataScopeService.generateSqlWhereCondition(
                List.of(userRule), "unknown_table"));
    }

    @Test
    void tableNameMatchingIsCaseInsensitiveAndTrimmed() {
        Map<String, Object> userRule = Map.of(
                "tableName", "sys_user", "permissionType", 1, "ruleExpression", "dept_id = 10");

        assertEquals("WHERE (dept_id = 10)", dataScopeService.generateSqlWhereCondition(
                List.of(userRule), "SYS_USER"));
        assertEquals("WHERE (dept_id = 10)", dataScopeService.generateSqlWhereCondition(
                List.of(userRule), " SYS_USER "));
    }
}
