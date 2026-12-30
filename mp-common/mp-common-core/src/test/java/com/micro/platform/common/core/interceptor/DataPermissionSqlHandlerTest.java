package com.micro.platform.common.core.interceptor;

import com.micro.platform.common.core.aspect.DataScopeContext;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.schema.Table;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DataPermissionSqlHandlerTest {

    private final DataPermissionSqlHandler handler = new DataPermissionSqlHandler();

    @AfterEach
    void clearContext() {
        while (DataScopeContext.conditionFor("maint_work_order") != null
                || DataScopeContext.conditionFor("sys_user") != null) {
            DataScopeContext.pop();
        }
    }

    @Test
    void appliesConditionOnlyToTheRequestedRealTable() {
        assertNull(handler.getSqlSegment(new Table("sys_user"), null, "selectUser"));

        DataScopeContext.push("maint_work_order", "assignee_id = 9001 AND status = 1");
        Expression expression = handler.getSqlSegment(new Table("`maint_work_order`"), null, "selectOrders");

        assertNotNull(expression);
        assertEquals("(assignee_id = 9001 AND status = 1)", expression.toString());
        assertNull(handler.getSqlSegment(new Table("maint_work_order_snapshot"), null, "selectSnapshot"));
        assertNull(handler.getSqlSegment(new Table("sys_user"), null, "selectUser"));
    }

    @Test
    void keepsOrConditionsGroupedWhenMybatisAndsTheExpression() {
        DataScopeContext.push("maint_work_order", "assignee_id = 1 OR reporter_id = 2");

        Expression expression = handler.getSqlSegment(new Table("maint_work_order"), null, "selectOrders");

        assertEquals("(assignee_id = 1 OR reporter_id = 2)", expression.toString());
    }

    @Test
    void usesTheNewestScopeForNestedAnnotatedCalls() {
        DataScopeContext.push("maint_work_order", "assignee_id = 1");
        DataScopeContext.push("maint_work_order", "assignee_id = 2");

        assertEquals("(assignee_id = 2)",
                handler.getSqlSegment(new Table("maint_work_order"), null, "selectOrders").toString());

        DataScopeContext.pop();
        assertEquals("(assignee_id = 1)",
                handler.getSqlSegment(new Table("maint_work_order"), null, "selectOrders").toString());
    }

    @Test
    void invalidConditionFailsClosedInsteadOfQueryingAllRows() {
        DataScopeContext.push("maint_work_order", "assignee_id = ");

        assertThrows(IllegalStateException.class,
                () -> handler.getSqlSegment(new Table("maint_work_order"), null, "selectOrders"));
    }

    @Test
    void doesNotApplyConditionsAcrossDifferentTables() {
        DataScopeContext.push("sys_user", "dept_id = 1");

        assertNull(handler.getSqlSegment(new Table("maint_work_order"), null, "selectOrders"));
    }
}
