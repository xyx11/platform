package com.micro.platform.common.core.exception;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.micro.platform.common.core.result.Result;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void attachLogAppender() {
        logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void detachLogAppender() {
        logger.detachAppender(appender);
        appender.stop();
    }

    @Test
    void expectedClientBusinessFailureIsLoggedAtWarnNotError() {
        Result<?> result = new GlobalExceptionHandler()
                .handleBusinessException(new BusinessException(404, "用户不存在"));

        assertEquals(404, result.getCode());
        assertEquals("用户不存在", result.getMessage());
        assertTrue(appender.list.stream().anyMatch(event ->
                event.getLevel() == Level.WARN && event.getFormattedMessage().contains("用户不存在")));
        assertFalse(appender.list.stream().anyMatch(event -> event.getLevel() == Level.ERROR),
                "expected 4xx business rejection must not be reported as ERROR");
    }

    @Test
    void serverSideBusinessFailureRemainsError() {
        Result<?> result = new GlobalExceptionHandler()
                .handleBusinessException(new BusinessException(500, "保存失败"));

        assertEquals(500, result.getCode());
        assertTrue(appender.list.stream().anyMatch(event ->
                event.getLevel() == Level.ERROR && event.getFormattedMessage().contains("保存失败")));
        assertFalse(appender.list.stream().anyMatch(event -> event.getLevel() == Level.WARN));
    }
}
