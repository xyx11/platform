package com.micro.platform.common.core.annotation;

import java.lang.annotation.*;

/**
 * 数据权限注解
 * 用于标记需要应用数据权限过滤的方法或类
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DataScope {
    /**
     * 要应用数据权限的目标表名。
     *
     * <p>必须与实际 SQL 中的表名匹配（忽略大小写），例如 {@code maint_work_order}。
     * 真实 SQL 拦截只会改写这一张表的查询，其他表不受影响。</p>
     */
    String type() default "";

    /**
     * 数据权限规则所属的菜单 ID。
     *
     * <p>例如维修工单列表对应 {@code sys_menu.menu_id = 3000}。必须显式配置为真实菜单，
     * 不再使用硬编码占位值。</p>
     */
    long menuId() default -1L;
}
