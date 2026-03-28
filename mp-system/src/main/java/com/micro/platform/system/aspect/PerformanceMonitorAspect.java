package com.micro.platform.system.aspect;

import com.micro.platform.system.annotation.MonitorPerformance;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 性能监控切面
 */
@Aspect
@Component
public class PerformanceMonitorAspect {

    private static final Logger log = LoggerFactory.getLogger(PerformanceMonitorAspect.class);

    @Around("@annotation(monitorPerformance)")
    public Object monitorPerformance(ProceedingJoinPoint joinPoint, MonitorPerformance monitorPerformance) throws Throwable {
        long startTime = System.currentTimeMillis();

        try {
            Object result = joinPoint.proceed();
            long endTime = System.currentTimeMillis();

            String methodName = joinPoint.getSignature().getName();
            String monitorName = monitorPerformance.value().isEmpty() ? methodName : monitorPerformance.value();

            log.info("性能监控 - 方法: {}, 耗时: {}ms", monitorName, endTime - startTime);

            return result;
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("性能监控 - 方法: {} 执行异常，耗时: {}ms", joinPoint.getSignature().getName(), endTime - startTime, e);
            throw e;
        }
    }
}