package com.micro.platform.common.core.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataPermissionInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.micro.platform.common.core.interceptor.DataPermissionSqlHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * 配置 MyBatis-Plus 插件
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        // v1 是私有化单租户，不再挂载租户行级插件；避免对无 tenant_id 的表拼条件。
        // 只对当前线程通过 @DataScope 压入条件的真实表应用行级过滤；其他 SQL 原样通过。
        interceptor.addInnerInterceptor(new DataPermissionInterceptor(new DataPermissionSqlHandler()));

        // 分页插件必须放在数据权限之后，count/分页 SQL 都经过同一份数据权限条件。
        PaginationInnerInterceptor paginationInnerInterceptor = new PaginationInnerInterceptor(DbType.MYSQL);
        paginationInnerInterceptor.setMaxLimit(500L);
        interceptor.addInnerInterceptor(paginationInnerInterceptor);

        return interceptor;
    }
}
