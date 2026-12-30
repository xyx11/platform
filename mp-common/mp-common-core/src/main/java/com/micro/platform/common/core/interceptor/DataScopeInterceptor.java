package com.micro.platform.common.core.interceptor;

import com.micro.platform.common.core.entity.LoginUser;
import com.micro.platform.common.core.util.SecurityUtil;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Properties;

/**
 * 数据权限拦截器
 * 用于在MyBatis执行SQL前添加数据权限过滤条件
 */
@Intercepts({
    @Signature(type = Executor.class, method = "query", args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
    @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class})
})
public class DataScopeInterceptor implements Interceptor {

    private static final Logger logger = LoggerFactory.getLogger(DataScopeInterceptor.class);

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        // Get the MappedStatement and parameter from the invocation
        Object[] args = invocation.getArgs();
        MappedStatement mappedStatement = (MappedStatement) args[0];
        Object parameter = args[1];

        // Get the bound SQL to analyze the query
        BoundSql boundSql = mappedStatement.getBoundSql(parameter);
        String sql = boundSql.getSql();

        logger.debug("Intercepted SQL: {}", sql);

        // Extract table name from SQL (simplified implementation)
        String tableName = extractTableNameFromSql(sql);

        // Get current user context
        Long userId = SecurityUtil.getUserId();
        if (userId == null) {
            // If no user is logged in, proceed with original invocation
            return invocation.proceed();
        }
        LoginUser loginUser = SecurityUtil.getLoginUser();
        if (loginUser == null) {
            // Token may be present without a persisted login session.
            return invocation.proceed();
        }

        // Get data permission rules for the user and table
        // In a real implementation, you would need to determine which menu/table this query relates to
        // For now, we'll use a placeholder approach
        Long menuId = 1L; // Placeholder - should be determined from the context

        // This is a simplified example - in practice, you'd want to map SQL statements to specific menus/tables
        if (tableName != null && !tableName.isEmpty()) {
            try {
                // Get data permission rules for this user and table
                // This would typically come from database or cache
                // For demonstration purposes, we'll just log the interception
                logger.debug("Data scope check for table: {}", tableName);

                // In a real implementation:
                // 1. Get data permission rules for this user and table
                // 2. Generate additional WHERE conditions
                // 3. Modify the SQL to include these conditions
                // This is typically handled by MyBatis plugins or by modifying the SQL manually

            } catch (Exception e) {
                logger.error("Error applying data scope in interceptor", e);
                throw e;
            }
        }

        // Proceed with the original invocation
        return invocation.proceed();
    }

    /**
     * 从SQL中提取表名（简化实现）
     */
    private String extractTableNameFromSql(String sql) {
        if (sql == null || sql.isEmpty()) {
            return null;
        }

        // Simple approach to extract table name from SELECT/UPDATE/DELETE statements
        sql = sql.trim().toUpperCase();

        if (sql.startsWith("SELECT")) {
            int fromIndex = sql.indexOf("FROM");
            if (fromIndex != -1) {
                int startIndex = fromIndex + 4;
                int endIndex = sql.indexOf("WHERE", startIndex);
                if (endIndex == -1) {
                    endIndex = sql.indexOf("ORDER", startIndex);
                }
                if (endIndex == -1) {
                    endIndex = sql.length();
                }
                String tableName = sql.substring(startIndex, endIndex).trim();
                return tableName.split("\\s+")[0]; // Get first word after FROM
            }
        } else if (sql.startsWith("UPDATE") || sql.startsWith("DELETE")) {
            int fromIndex = sql.indexOf("FROM");
            if (fromIndex != -1) {
                int startIndex = fromIndex + 4;
                String tableName = sql.substring(startIndex).trim();
                return tableName.split("\\s+")[0];
            }
        }

        return null;
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
        // No properties to set
    }
}
