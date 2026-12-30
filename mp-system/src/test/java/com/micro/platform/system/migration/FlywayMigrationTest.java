package com.micro.platform.system.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class FlywayMigrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("micro_platform")
            .withUsername("test")
            .withPassword("test");

    @Test
    void migrationsApplyAndRemoveArchivedTables() throws Exception {
        Flyway flyway = Flyway.configure()
                .dataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword())
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion("1")
                .placeholderReplacement(false)
                .load();

        MigrateResult result = flyway.migrate();

        assertTrue(result.migrationsExecuted >= 21, "expected V1-V21");
        try (Connection connection = MYSQL.createConnection("")) {
            List<String> tables = new ArrayList<>();
            try (ResultSet rs = connection.createStatement().executeQuery(
                    "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE()")) {
                while (rs.next()) {
                    tables.add(rs.getString(1).toLowerCase());
                }
            }
            assertTrue(tables.contains("maint_work_order"));
            assertTrue(tables.contains("maint_work_order_event"));
            assertTrue(tables.contains("maint_work_order_comment"));
            assertTrue(tables.contains("maint_work_order_attachment"));
            assertTrue(tables.contains("sys_notification_template"));
            assertTrue(tables.contains("sys_notification_outbox"));
            assertTrue(tables.contains("sys_user_mfa"));
            assertTrue(tables.contains("sys_user_mfa_recovery"));
            assertTrue(tables.contains("sys_password_history"));
            assertTrue(tables.contains("sys_data_permission_rule"));
            assertTrue(tables.contains("sys_audit_log"));
            assertTrue(tables.contains("sys_user"));
            assertTrue(tables.contains("flyway_schema_history"));
            assertFalse(tables.contains("sys_command_log"));
            assertFalse(tables.contains("sys_tenant"));
            assertFalse(tables.contains("sys_job"));
            assertFalse(tables.contains("sys_data_permission"));
            try (ResultSet column = connection.createStatement().executeQuery(
                    "SELECT column_name FROM information_schema.columns WHERE table_schema = DATABASE() " +
                            "AND table_name = 'maint_work_order' AND column_name = 'process_instance_id'")) {
                assertTrue(column.next());
            }
            try (ResultSet column = connection.createStatement().executeQuery(
                    "SELECT column_name FROM information_schema.columns WHERE table_schema = DATABASE() " +
                            "AND table_name = 'sys_message' AND column_name = 'expire_time'")) {
                assertTrue(column.next());
            }
            try (ResultSet column = connection.createStatement().executeQuery(
                    "SELECT column_name FROM information_schema.columns WHERE table_schema = DATABASE() " +
                            "AND table_name = 'sys_user' AND column_name = 'password_update_time'")) {
                assertTrue(column.next());
            }
            List<String> workflowPermissions = new ArrayList<>();
            try (ResultSet permissions = connection.createStatement().executeQuery(
                    "SELECT permission FROM sys_menu WHERE permission LIKE 'system:workflow:%' " +
                            "AND status = 1 AND deleted = 0 ORDER BY permission")) {
                while (permissions.next()) {
                    workflowPermissions.add(permissions.getString(1));
                }
            }
            assertEquals(List.of(
                    "system:workflow:activate",
                    "system:workflow:complete",
                    "system:workflow:delegate",
                    "system:workflow:delete",
                    "system:workflow:deploy",
                    "system:workflow:query",
                    "system:workflow:save",
                    "system:workflow:start",
                    "system:workflow:suspend",
                    "system:workflow:transfer"
            ), workflowPermissions, "all workflow controller permissions must be assignable via sys_menu");
            List<String> dataPermissionPermissions = new ArrayList<>();
            try (ResultSet permissions = connection.createStatement().executeQuery(
                    "SELECT permission FROM sys_menu WHERE permission LIKE 'system:data-permission:%' " +
                            "AND status = 1 AND deleted = 0 ORDER BY permission")) {
                while (permissions.next()) {
                    dataPermissionPermissions.add(permissions.getString(1));
                }
            }
            assertEquals(List.of(
                    "system:data-permission:add",
                    "system:data-permission:edit",
                    "system:data-permission:query",
                    "system:data-permission:remove"
            ), dataPermissionPermissions, "data-permission controller permissions must be assignable via sys_menu");
            List<String> standardSystemPermissions = new ArrayList<>();
            try (ResultSet permissions = connection.createStatement().executeQuery(
                    "SELECT permission FROM sys_menu WHERE permission REGEXP " +
                            "'^system:(user|role|menu|dept|dict|post|config|log|loginlog|notice|todo|license):' " +
                            "AND status = 1 AND deleted = 0 ORDER BY permission")) {
                while (permissions.next()) {
                    standardSystemPermissions.add(permissions.getString(1));
                }
            }
            assertEquals(List.of(
                    "system:config:add",
                    "system:config:edit",
                    "system:config:query",
                    "system:config:remove",
                    "system:dept:add",
                    "system:dept:edit",
                    "system:dept:query",
                    "system:dept:remove",
                    "system:dict:add",
                    "system:dict:edit",
                    "system:dict:query",
                    "system:dict:remove",
                    "system:license:query",
                    "system:license:reload",
                    "system:log:query",
                    "system:log:remove",
                    "system:loginlog:query",
                    "system:loginlog:remove",
                    "system:menu:add",
                    "system:menu:edit",
                    "system:menu:query",
                    "system:menu:remove",
                    "system:notice:add",
                    "system:notice:edit",
                    "system:notice:query",
                    "system:notice:remove",
                    "system:post:add",
                    "system:post:edit",
                    "system:post:query",
                    "system:post:remove",
                    "system:role:add",
                    "system:role:edit",
                    "system:role:query",
                    "system:role:remove",
                    "system:todo:add",
                    "system:todo:edit",
                    "system:todo:query",
                    "system:todo:remove",
                    "system:user:add",
                    "system:user:edit",
                    "system:user:query",
                    "system:user:remove"
            ), standardSystemPermissions, "standard system controller permissions must be assignable via sys_menu");
            try (ResultSet menu = connection.createStatement().executeQuery(
                    "SELECT COUNT(*) FROM sys_menu WHERE parent_id = 6300 AND type = 2 " +
                            "AND status = 1 AND deleted = 0")) {
                assertTrue(menu.next());
                assertEquals(12, menu.getInt(1), "all 12 permission-gated standard pages must be present");
            }
            try (ResultSet menu = connection.createStatement().executeQuery(
                    "SELECT COUNT(*) FROM sys_menu WHERE menu_id = 6300 AND parent_id = 0 " +
                            "AND type = 1 AND path = '/system' AND status = 1 AND deleted = 0")) {
                assertTrue(menu.next());
                assertEquals(1, menu.getInt(1), "the standard system directory must be present");
            }
            try (ResultSet roleGrants = connection.createStatement().executeQuery(
                    "SELECT COUNT(*) FROM sys_role_menu WHERE menu_id BETWEEN 6300 AND 63121")) {
                assertTrue(roleGrants.next());
                assertEquals(0, roleGrants.getInt(1), "standard menus must not be granted by default");
            }
            List<String> controllerOnlyPermissions = new ArrayList<>();
            try (ResultSet permissions = connection.createStatement().executeQuery(
                    "SELECT permission FROM sys_menu WHERE menu_id BETWEEN 63130 AND 63149 " +
                            "AND parent_id = 6300 AND type = 3 AND status = 1 AND deleted = 0 " +
                            "ORDER BY permission")) {
                while (permissions.next()) {
                    controllerOnlyPermissions.add(permissions.getString(1));
                }
            }
            assertEquals(List.of(
                    "system:audit-log:clear",
                    "system:audit-log:list",
                    "system:audit-log:query",
                    "system:audit-log:remove",
                    "system:file:query",
                    "system:file:remove",
                    "system:file:upload",
                    "system:form-data:audit",
                    "system:form-data:list",
                    "system:form-data:query",
                    "system:form-data:remove",
                    "system:index:query",
                    "system:message:add",
                    "system:message:list",
                    "system:message:query",
                    "system:message:remove",
                    "system:message:withdraw",
                    "system:notification:send",
                    "system:ws:broadcast",
                    "system:ws:send"
            ), controllerOnlyPermissions, "all remaining controller permissions must be assignable via sys_menu");
            try (ResultSet count = connection.createStatement().executeQuery(
                    "SELECT COUNT(*) FROM sys_menu WHERE permission REGEXP '^system:' " +
                            "AND status = 1 AND deleted = 0")) {
                assertTrue(count.next());
                assertEquals(82, count.getInt(1),
                        "every system permission referenced by a controller must have exactly one menu row");
            }
            try (ResultSet roleGrants = connection.createStatement().executeQuery(
                    "SELECT COUNT(*) FROM sys_role_menu WHERE menu_id BETWEEN 63130 AND 63149")) {
                assertTrue(roleGrants.next());
                assertEquals(0, roleGrants.getInt(1), "new permission leaves must not be granted by default");
            }
        }
        assertEquals(21, flyway.info().applied().length);
    }
}
