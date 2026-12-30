package com.micro.platform.system.notification;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NotificationTemplateRendererTest {

    private final NotificationTemplateRenderer renderer = new NotificationTemplateRenderer();

    @Test
    void replacesPlaceholders() {
        String result = renderer.render("工单 ${orderNo} / ${orderTitle}",
                Map.of("orderNo", "WO1", "orderTitle", "漏水"), false);
        assertEquals("工单 WO1 / 漏水", result);
    }

    @Test
    void missingVariableBecomesEmpty() {
        assertEquals("工单 ", renderer.render("工单 ${missing}", Map.of(), false));
    }

    @Test
    void escapesHtmlForEmail() {
        String result = renderer.render("<p>${title}</p>",
                Map.of("title", "<script>alert(1)</script>"), true);
        assertEquals("<p>&lt;script&gt;alert(1)&lt;/script&gt;</p>", result);
    }

    @Test
    void leavesPlainTextWithoutPlaceholdersUntouched() {
        assertEquals("无变量", renderer.render("无变量", Map.of(), true));
    }
}
