package com.micro.platform.system.plugin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 数据权限插件初始化器
 * 在应用启动时初始化数据权限插件功能
 */
@Component
public class DataPermissionPluginInitializer implements CommandLineRunner {

    @Autowired
    private DataPermissionPluginConfiguration configuration;

    @Override
    public void run(String... args) throws Exception {
        // 应用启动时初始化插件
        System.out.println("正在初始化数据权限插件...");
        configuration.init();
        System.out.println("数据权限插件初始化完成");
    }
}