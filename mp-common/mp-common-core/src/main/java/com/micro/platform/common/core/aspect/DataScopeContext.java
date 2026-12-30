package com.micro.platform.common.core.aspect;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * 当前线程正在生效的数据权限 SQL 条件。
 *
 * <p>{@link DataScopeAspect} 在进入带 {@code @DataScope} 的方法时压入条件，
 * MyBatis 的 {@code DataPermissionInterceptor} 再按实际查询的表名取出条件。
 * 方法结束后必须弹出，避免线程复用或请求结束后把条件泄漏给后续查询。</p>
 */
public final class DataScopeContext {

    private static final ThreadLocal<Deque<Scope>> STACK = ThreadLocal.withInitial(ArrayDeque::new);

    private DataScopeContext() {
    }

    public static void push(String tableName, String condition) {
        Scope scope = new Scope(normalize(tableName), condition);
        STACK.get().push(scope);
    }

    /**
     * @return 当前线程为指定表设置的 SQL 条件；没有条件时返回 {@code null}
     */
    public static String conditionFor(String tableName) {
        String normalized = normalize(tableName);
        if (normalized.isEmpty()) {
            return null;
        }
        for (Scope scope : STACK.get()) {
            if (normalized.equals(scope.tableName())) {
                return scope.condition();
            }
        }
        return null;
    }

    /**
     * 必须与每个 push 一一配对，通常放在 finally 中。
     */
    public static void pop() {
        Deque<Scope> stack = STACK.get();
        if (stack.isEmpty()) {
            throw new IllegalStateException("DataScopeContext 栈为空，push/pop 不匹配");
        }
        stack.pop();
        if (stack.isEmpty()) {
            STACK.remove();
        }
    }

    private static String normalize(String tableName) {
        if (tableName == null) {
            return "";
        }
        String normalized = tableName.trim().replace("`", "").toLowerCase(Locale.ROOT);
        int dot = normalized.lastIndexOf('.');
        return dot >= 0 ? normalized.substring(dot + 1) : normalized;
    }

    private record Scope(String tableName, String condition) {
    }
}
