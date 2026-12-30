package com.micro.platform.system.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.micro.platform.system.license.LicenseEnforcementInterceptor;
import com.micro.platform.system.license.LicenseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 配置（覆盖 mp-common-security 中的默认配置）
 */
@Configuration
public class SecurityConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private final LicenseService licenseService;
    private final ObjectMapper objectMapper;

    public SecurityConfig(LicenseService licenseService, ObjectMapper objectMapper) {
        this.licenseService = licenseService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        log.info("初始化 Sa-Token 拦截器（本地配置）");

        // License 强制模式开启时，业务接口实时校验到期状态；登录、授权管理与健康检查
        // 保持可用，确保管理员可以登录、续期并重新加载 License。
        registry.addInterceptor(new LicenseEnforcementInterceptor(licenseService, objectMapper))
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/auth/**",
                        "/system/license/**",
                        "/actuator/health",
                        "/actuator/info",
                        "/uploads/avatar/**",
                        "/error",
                        "/doc.html",
                        "/webjars/**",
                        "/v3/api-docs/**",
                        "/knife4j/**",
                        "/swagger-resources/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/favicon.ico",
                        "/static/**",
                        "/public/**",
                        "/assets/**",
                        "/node_modules/**",
                        "/@vite/**",
                        "/@id/**",
                        "/@fs/**"
                );

        // 注册 Sa-Token 拦截器，校验规则为 StpUtil.checkLogin() 登录校验
        registry.addInterceptor(new SaInterceptor(handle -> StpUtil.checkLogin()))
                .addPathPatterns("/**")
                .excludePathPatterns(
                        // 认证相关接口
                        "/auth/**",
                        // 验证码
                        "/captcha",
                        // Swagger / API 文档
                        "/doc.html",
                        "/webjars/**",
                        "/v3/api-docs/**",
                        "/knife4j/**",
                        "/swagger-resources/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        // 仅健康/版本公开；metrics/prometheus 需要登录
                        "/actuator/health",
                        "/actuator/info",
                        "/uploads/avatar/**",
                        // 错误页面
                        "/error",
                        // 静态资源
                        "/favicon.ico",
                        "/static/**",
                        "/public/**",
                        // WebSocket
                        "/ws/**"
                );

        log.info("Sa-Token 拦截器初始化完成（本地配置）");
    }
}
