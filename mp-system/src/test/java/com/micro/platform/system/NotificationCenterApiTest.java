package com.micro.platform.system;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.micro.platform.system.notification.EmailSender;
import com.micro.platform.system.service.NotificationOutboxService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 通知生产化：模板渲染、工单通知入出箱、失败退避重试、消息过期清理。
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
@Import(NotificationCenterApiTest.FakeMailConfig.class)
class NotificationCenterApiTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("micro_platform")
            .withUsername("root")
            .withPassword("test");

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:latest"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.dynamic.datasource.master.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.dynamic.datasource.master.username", MYSQL::getUsername);
        registry.add("spring.datasource.dynamic.datasource.master.password", MYSQL::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("flowable.async-executor-activate", () -> false);
        registry.add("file.upload.path", () -> System.getProperty("java.io.tmpdir") + "/micro-platform-test-uploads");
        registry.add("notification.email.enabled", () -> true);
        registry.add("notification.email.dispatch-initial-delay-ms", () -> 3_600_000);
        registry.add("notification.email.dispatch-interval-ms", () -> 3_600_000);
        registry.add("notification.message.cleanup-enabled", () -> false);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private NotificationOutboxService outboxService;

    @Autowired
    private FakeEmailSender emailSender;

    @Test
    void workOrderAssignRendersTemplateAndEnqueuesEmail() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        long techId = createUser(9101, "notify-tech", "notify-tech@example.com");

        String title = "通知模板工单-" + System.nanoTime();
        long workOrderId = createWorkOrder(admin, title);
        mockMvc.perform(put("/system/workorder/" + workOrderId + "/assign")
                        .param("assigneeId", String.valueOf(techId))
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());

        String tech = login("notify-tech").path("accessToken").asText();
        MvcResult messages = mockMvc.perform(get("/system/message/my-messages")
                        .param("pageNum", "1")
                        .param("pageSize", "50")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode records = objectMapper.readTree(messages.getResponse().getContentAsByteArray())
                .path("data").path("records");
        boolean rendered = false;
        List<String> titles = new java.util.ArrayList<>();
        for (JsonNode record : records) {
            assertNotNull(record.path("expireTime").asText(null), "message must carry expireTime");
            titles.add(record.path("title").asText());
            if (record.path("title").asText().equals("新维修工单：" + title)) {
                rendered = true;
            }
        }
        assertTrue(rendered, "titles=" + titles + ", expected=新维修工单：" + title);

        Integer pending = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_notification_outbox WHERE biz_id = ? AND recipient = ? AND status = 'PENDING'",
                Integer.class, String.valueOf(workOrderId), "notify-tech@example.com");
        assertEquals(1, pending);

        MvcResult dispatch = mockMvc.perform(post("/system/notification/outbox/dispatch")
                        .param("limit", "50")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        String dispatchBody = dispatch.getResponse().getContentAsString();
        assertEquals(200, objectMapper.readTree(dispatchBody).path("code").asInt(), "dispatch=" + dispatchBody);
        assertTrue(objectMapper.readTree(dispatchBody).path("data").asInt() >= 1, "dispatch=" + dispatchBody);
        String outboxStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM sys_notification_outbox WHERE biz_id = ? AND recipient = ?",
                String.class, String.valueOf(workOrderId), "notify-tech@example.com");
        assertEquals("SENT", outboxStatus);
        assertTrue(emailSender.sent.stream().anyMatch(item -> item.contains("notify-tech@example.com")));
    }

    @Test
    void failedEmailIsRetriedWithBackoffAndCanSucceed() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        jdbcTemplate.update("DELETE FROM sys_notification_outbox");
        String recipient = "retry-" + System.nanoTime() + "@example.com";
        outboxService.enqueueEmail("TEST_RETRY", recipient, "重试测试", "<p>retry</p>", "TEST", "1");

        emailSender.failures.set(1);
        MvcResult retryDispatch = mockMvc.perform(post("/system/notification/outbox/dispatch")
                        .param("limit", "50")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        String retryDispatchBody = retryDispatch.getResponse().getContentAsString();
        assertEquals(200, objectMapper.readTree(retryDispatchBody).path("code").asInt(), "dispatch=" + retryDispatchBody);

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM sys_notification_outbox WHERE recipient = ?", String.class, recipient);
        Integer retryCount = jdbcTemplate.queryForObject(
                "SELECT retry_count FROM sys_notification_outbox WHERE recipient = ?", Integer.class, recipient);
        assertEquals("PENDING", status);
        assertEquals(1, retryCount);

        jdbcTemplate.update("UPDATE sys_notification_outbox SET next_retry_time = DATE_SUB(NOW(), INTERVAL 1 MINUTE) " +
                "WHERE recipient = ?", recipient);
        mockMvc.perform(post("/system/notification/outbox/dispatch")
                        .param("limit", "50")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
        assertEquals("SENT", jdbcTemplate.queryForObject(
                "SELECT status FROM sys_notification_outbox WHERE recipient = ?", String.class, recipient));
    }

    @Test
    void expiredMessagesAreHiddenAndCleanupMarksThemDeleted() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        long adminId = 1L;
        jdbcTemplate.update("INSERT INTO sys_message (id, message_type, title, content, receiver_id, is_read, " +
                        "send_status, create_time, expire_time, deleted) VALUES (?, 1, ?, 'x', ?, 0, 1, " +
                        "DATE_SUB(NOW(), INTERVAL 200 DAY), NULL, 0)",
                92001L, "旧消息", adminId);
        jdbcTemplate.update("INSERT INTO sys_message (id, message_type, title, content, receiver_id, is_read, " +
                        "send_status, create_time, expire_time, deleted) VALUES (?, 1, ?, 'x', ?, 0, 1, NOW(), " +
                        "DATE_SUB(NOW(), INTERVAL 1 DAY), 0)",
                92002L, "已过期消息", adminId);
        jdbcTemplate.update("INSERT INTO sys_message (id, message_type, title, content, receiver_id, is_read, " +
                        "send_status, create_time, expire_time, deleted) VALUES (?, 1, ?, 'x', ?, 0, 1, NOW(), " +
                        "DATE_ADD(NOW(), INTERVAL 30 DAY), 0)",
                92003L, "有效消息", adminId);

        MvcResult cleanup = mockMvc.perform(post("/system/message/cleanup")
                        .param("days", "90")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(objectMapper.readTree(cleanup.getResponse().getContentAsString())
                .path("data").asInt() >= 2);
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT deleted FROM sys_message WHERE id = 92001", Integer.class));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT deleted FROM sys_message WHERE id = 92002", Integer.class));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT deleted FROM sys_message WHERE id = 92003", Integer.class));

        // 未清理的过期消息也不能出现在列表/未读数里
        jdbcTemplate.update("INSERT INTO sys_message (id, message_type, title, content, receiver_id, is_read, " +
                        "send_status, create_time, expire_time, deleted) VALUES (?, 1, ?, 'x', ?, 0, 1, NOW(), " +
                        "DATE_SUB(NOW(), INTERVAL 1 HOUR), 0)",
                92004L, "列表应隐藏", adminId);
        MvcResult list = mockMvc.perform(get("/system/message/my-messages")
                        .param("pageNum", "1")
                        .param("pageSize", "100")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        String body = list.getResponse().getContentAsString();
        assertTrue(!body.contains("列表应隐藏"));

        int unreadWithExpired = unreadCount(admin);
        jdbcTemplate.update("INSERT INTO sys_message (id, message_type, title, content, receiver_id, is_read, " +
                        "send_status, create_time, expire_time, deleted) VALUES (?, 1, ?, 'x', ?, 0, 1, NOW(), " +
                        "DATE_ADD(NOW(), INTERVAL 30 DAY), 0)",
                92005L, "有效未读", adminId);
        assertEquals(unreadWithExpired + 1, unreadCount(admin),
                "expired unread message must not be counted");
    }

    @Test
    void templateCrudAndBuiltinDeleteIsRejected() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        String code = "TEST_TEMPLATE_" + System.nanoTime();
        String createBody = objectMapper.createObjectNode()
                .put("templateCode", code)
                .put("templateName", "测试模板")
                .put("titleTemplate", "标题 ${orderNo}")
                .put("contentTemplate", "内容 ${orderTitle}")
                .put("channels", "INAPP,EMAIL")
                .put("enabled", 1)
                .toString();
        MvcResult create = mockMvc.perform(post("/system/notification/template")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andReturn();
        long id = objectMapper.readTree(create.getResponse().getContentAsString())
                .path("data").path("templateId").asLong();
        assertTrue(id > 0);

        MvcResult list = mockMvc.perform(get("/system/notification/template/list")
                        .param("templateCode", code)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(1, objectMapper.readTree(list.getResponse().getContentAsString())
                .path("data").path("total").asInt());

        MvcResult update = mockMvc.perform(put("/system/notification/template")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode()
                                .put("templateId", id)
                                .put("templateCode", code)
                                .put("templateName", "测试模板-改")
                                .put("titleTemplate", "标题2 ${orderNo}")
                                .put("contentTemplate", "内容2")
                                .put("channels", "INAPP")
                                .put("enabled", 0)
                                .toString()))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(200, objectMapper.readTree(update.getResponse().getContentAsString()).path("code").asInt());

        mockMvc.perform(delete("/system/notification/template/" + id)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());

        MvcResult builtinDelete = mockMvc.perform(delete("/system/notification/template/1")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(400, objectMapper.readTree(builtinDelete.getResponse().getContentAsString())
                .path("code").asInt());
    }

    @Test
    void batchSendParsesJsonAndDeliversIsolatedMessageCopies() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        long firstId = 9301;
        long secondId = 9302;
        createUser(firstId, "notify-batch-a", "notify-batch-a@example.com");
        createUser(secondId, "notify-batch-b", "notify-batch-b@example.com");
        String title = "批量隔离-" + System.nanoTime();
        var request = objectMapper.createObjectNode();
        request.set("message", objectMapper.createObjectNode()
                .put("title", title)
                .put("content", "仅接收人可见")
                .put("messageType", 1)
                .put("level", 1)
                .put("senderName", "伪造发送者"));
        request.set("receiverIds", objectMapper.createArrayNode()
                .add(firstId).add(secondId).add(firstId));
        String body = request.toString();
        try {
            MvcResult sent = mockMvc.perform(post("/system/message/batch-send")
                            .header("Authorization", "Bearer " + admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andReturn();
            String response = sent.getResponse().getContentAsString();
            assertEquals(200, objectMapper.readTree(response).path("code").asInt(), "body=" + response);

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT id, receiver_id, is_read FROM sys_message WHERE title = ? ORDER BY receiver_id",
                    title);
            assertEquals(2, rows.size(), "one message per unique receiver");
            assertEquals(firstId, ((Number) rows.get(0).get("receiver_id")).longValue());
            assertEquals(secondId, ((Number) rows.get(1).get("receiver_id")).longValue());
            assertEquals(0, ((Number) rows.get(0).get("is_read")).intValue());
            assertEquals(0, ((Number) rows.get(1).get("is_read")).intValue());

            String firstToken = login("notify-batch-a").path("accessToken").asText();
            String secondToken = login("notify-batch-b").path("accessToken").asText();
            JsonNode firstMessage = findMessage(firstToken, title);
            JsonNode secondMessage = findMessage(secondToken, title);
            assertNotNull(firstMessage);
            assertNotNull(secondMessage);
            assertTrue(firstMessage.path("id").asLong() != secondMessage.path("id").asLong());
            assertEquals(0, firstMessage.path("isRead").asInt());
            assertEquals(0, secondMessage.path("isRead").asInt());
            assertNull(findMessage(admin, title), "non-recipient must not see the message");

            MvcResult read = mockMvc.perform(post("/system/message/mark-read/" + firstMessage.path("id").asLong())
                            .header("Authorization", "Bearer " + firstToken))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(200, objectMapper.readTree(read.getResponse().getContentAsString()).path("code").asInt());
            assertEquals(1, findMessage(firstToken, title).path("isRead").asInt());
            assertEquals(0, findMessage(secondToken, title).path("isRead").asInt(),
                    "reading by one recipient must not mark another recipient's copy read");
        } finally {
            jdbcTemplate.update("DELETE FROM sys_message WHERE title = ?", title);
        }
    }

    @Test
    void sendMessageBroadcastCreatesPerUserCopies() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        String title = "广播副本-" + System.nanoTime();
        String body = objectMapper.createObjectNode()
                .put("title", title)
                .put("content", "广播内容")
                .put("messageType", 1)
                .put("level", 1)
                .put("receiverId", 0)
                .toString();
        try {
            MvcResult sent = mockMvc.perform(post("/system/message/send")
                            .header("Authorization", "Bearer " + admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(200, objectMapper.readTree(sent.getResponse().getContentAsString()).path("code").asInt());
            Integer activeUsers = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE status = 1 AND deleted = 0", Integer.class);
            Integer copies = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_message WHERE title = ?", Integer.class, title);
            assertEquals(activeUsers, copies, "broadcast must create one independent copy per active user");
            Integer broadcastRows = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_message WHERE title = ? AND (receiver_id IS NULL OR receiver_id = 0)",
                    Integer.class, title);
            assertEquals(0, broadcastRows);
            JsonNode adminMessage = findMessage(admin, title);
            assertNotNull(adminMessage);
            assertTrue(adminMessage.path("receiverId").asLong() > 0);
        } finally {
            jdbcTemplate.update("DELETE FROM sys_message WHERE title = ?", title);
        }
    }

    private JsonNode findMessage(String token, String title) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/message/my-messages")
                        .param("pageNum", "1")
                        .param("pageSize", "500")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode records = objectMapper.readTree(result.getResponse().getContentAsByteArray())
                .path("data").path("records");
        for (JsonNode record : records) {
            if (title.equals(record.path("title").asText())) {
                return record;
            }
        }
        return null;
    }

    private int unreadCount(String token) throws Exception {
        return objectMapper.readTree(mockMvc.perform(get("/system/message/unread-count")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).path("data").asInt();
    }

    private long createWorkOrder(String token, String title) throws Exception {
        MvcResult create = mockMvc.perform(post("/system/workorder")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode()
                                .put("title", title)
                                .put("equipmentName", "通知设备")
                                .toString()))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(create.getResponse().getContentAsString())
                .path("data").path("workOrderId").asLong();
    }

    private long createUser(long userId, String username, String email) {
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        jdbcTemplate.update("INSERT INTO sys_user (user_id, username, password, nickname, email, status, " +
                        "create_time, deleted) VALUES (?, ?, ?, ?, ?, 1, NOW(), 0) " +
                        "ON DUPLICATE KEY UPDATE password = VALUES(password), email = VALUES(email)",
                userId, username, passwordHash, username, email);
        jdbcTemplate.update("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (?, 11)", userId);
        return userId;
    }

    private JsonNode login(String username) throws Exception {
        MvcResult captcha = mockMvc.perform(get("/auth/captcha"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode captchaData = objectMapper.readTree(captcha.getResponse().getContentAsString()).path("data");
        String captchaKey = captchaData.path("captchaKey").asText();
        String raw = stringRedisTemplate.opsForValue().get("captcha:" + captchaKey);
        String captchaCode = objectMapper.readValue(raw, String.class);

        String body = objectMapper.createObjectNode()
                .put("username", username)
                .put("password", "admin123")
                .put("captchaKey", captchaKey)
                .put("captchaCode", captchaCode)
                .toString();
        MvcResult login = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode data = objectMapper.readTree(login.getResponse().getContentAsString()).path("data");
        assertTrue(!data.path("accessToken").asText().isBlank(), "login failed for " + username);
        return data;
    }

    @TestConfiguration
    static class FakeMailConfig {
        @Bean
        @Primary
        FakeEmailSender fakeEmailSender() {
            return new FakeEmailSender();
        }
    }

    static class FakeEmailSender implements EmailSender {
        final AtomicInteger failures = new AtomicInteger(0);
        final List<String> sent = new CopyOnWriteArrayList<>();

        @Override
        public void sendHtml(String to, String subject, String html) throws Exception {
            if (failures.get() > 0) {
                failures.decrementAndGet();
                throw new IllegalStateException("smtp down");
            }
            sent.add(to + "|" + subject);
        }
    }
}
