package com.micro.platform.system.license;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 强制授权模式下，License 失效时跳过后台定时任务，避免到期后继续产生消息、邮件等副作用。
 */
@Aspect
@Component
public class LicenseScheduledGuard {

    private static final Logger log = LoggerFactory.getLogger(LicenseScheduledGuard.class);

    private final LicenseService licenseService;

    public LicenseScheduledGuard(LicenseService licenseService) {
        this.licenseService = licenseService;
    }

    @Around("@annotation(org.springframework.scheduling.annotation.Scheduled)")
    public Object skipWhenUnlicensed(ProceedingJoinPoint joinPoint) throws Throwable {
        if (licenseService.isOperational()) {
            return joinPoint.proceed();
        }
        if (log.isDebugEnabled()) {
            log.debug("License 已失效，跳过后台任务：{}", joinPoint.getSignature().toShortString());
        }
        return null;
    }
}
