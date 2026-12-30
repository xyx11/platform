package com.micro.platform.common.core.interceptor;

import com.baomidou.mybatisplus.extension.plugins.handler.MultiDataPermissionHandler;
import com.micro.platform.common.core.aspect.DataScopeContext;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.Parenthesis;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 把 {@link com.micro.platform.common.core.annotation.DataScope} 计算出的行级条件
 * 注入 MyBatis-Plus 的数据权限拦截器。
 *
 * <p>返回 {@code null} 表示当前表没有数据权限过滤；有过滤时返回一个带括号的
 * JSqlParser 表达式，MyBatis-Plus 会用 AND 将其与原有 WHERE 合并。
 * 规则由具备数据权限管理权限的配置写入；解析失败会抛出异常并中止查询，
 * 不会退化成无此过滤条件的查询。</p>
 */
public class DataPermissionSqlHandler implements MultiDataPermissionHandler {

    private static final Logger logger = LoggerFactory.getLogger(DataPermissionSqlHandler.class);

    @Override
    public Expression getSqlSegment(Table table, Expression where, String mappedStatementId) {
        if (table == null) {
            return null;
        }
        String condition = DataScopeContext.conditionFor(table.getName());
        if (StringUtils.isBlank(condition)) {
            return null;
        }
        try {
            // 必须完整消费输入；默认的 allowPartialParse 会把 "a = " 解析成 "a"（一个非空列），
            // 在 MySQL 中可能退化为“所有行都满足”的危险条件。
            return new Parenthesis(CCJSqlParserUtil.parseCondExpression(condition, false));
        } catch (JSQLParserException e) {
            logger.error("Invalid data-scope SQL condition for table {}: {}", table.getName(), condition);
            throw new IllegalStateException(
                    "Invalid data-scope SQL condition for table " + table.getName(), e);
        }
    }
}
