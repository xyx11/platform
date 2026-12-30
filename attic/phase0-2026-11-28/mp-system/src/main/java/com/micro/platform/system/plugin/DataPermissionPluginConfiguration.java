package com.micro.platform.system.plugin;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * 数据权限插件配置类
 * 用于配置和启用数据权限相关插件功能
 */
@Configuration
@ComponentScan(basePackages = "com.micro.platform.system.plugin")
public class DataPermissionPluginConfiguration {

    /**
     * 插件初始化方法
     */
    public void init() {
        // 初始化插件相关配置
        System.out.println("数据权限插件已初始化");
    }
}