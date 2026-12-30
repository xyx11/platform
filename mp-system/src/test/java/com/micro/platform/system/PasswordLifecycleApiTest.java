package com.micro.platform.system;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.micro.platform.auth.password.PasswordHistoryService;
import com.micro.platform.common.core.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 密码过期强制修改 + 历史密码禁止复用。
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class PasswordLifecycleApiTest {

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
        registry.add("auth.security.password-expire-days", () -> 1);
        registry.add("auth.security.password-history-count", () -> 3);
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
    private PasswordHistoryService passwordHistoryService;

    @Test
    void expiredPasswordMustBeChangedBeforeTokenIssued() throws Exception {
        String hash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        jdbcTemplate.update("INSERT INTO sys_user (user_id, username, password, nickname, status, " +
                        "password_update_time, create_time, deleted) " +
                        "VALUES (9501, 'expired-user', ?, 'Expired', 1, DATE_SUB(NOW(), INTERVAL 2 DAY), NOW(), 0) " +
                        "ON DUPLICATE KEY UPDATE password = VALUES(password), " +
                        "password_update_time = VALUES(password_update_time)",
                hash);

        JsonNode login = login("expired-user", "admin123");
        assertEquals(200, login.path("code").asInt());
        assertTrue(login.path("data").path("passwordExpired").asBoolean());
        assertFalse(login.path("data").path("passwordTicket").asText().isBlank());

        String ticket = login.path("data").path("passwordTicket").asText();
        JsonNode weak = expire(ticket, "weak");
        assertNotEquals200(weak);
        JsonNode changed = expire(ticket, "NewPass123");
        assertEquals(200, changed.path("code").asInt());
        assertFalse(changed.path("data").path("accessToken").asText().isBlank());

        JsonNode again = login("expired-user", "NewPass123");
        assertEquals(200, again.path("code").asInt());
        assertFalse(again.path("data").has("passwordExpired")
                && again.path("data").path("passwordExpired").asBoolean());
    }

    @Test
    void historyRejectsRecentlyUsedPassword() {
        String currentHash = new BCryptPasswordEncoder().encode("NewPass123");
        jdbcTemplate.update("INSERT INTO sys_user (user_id, username, password, nickname, status, " +
                        "password_update_time, create_time, deleted) " +
                        "VALUES (9502, 'history-user', ?, 'History', 1, NOW(), NOW(), 0) " +
                        "ON DUPLICATE KEY UPDATE password = VALUES(password)",
                currentHash);
        passwordHistoryService.record(9502L, new BCryptPasswordEncoder().encode("OldPass123"));

        assertThrows(BusinessException.class,
                () -> passwordHistoryService.checkNotReused(9502L, "OldPass123", currentHash));
        assertThrows(BusinessException.class,
                () -> passwordHistoryService.checkNotReused(9502L, "NewPass123", currentHash));
        passwordHistoryService.checkNotReused(9502L, "FreshPass123", currentHash);
    }

    private JsonNode login(String username, String password) throws Exception {
        MvcResult captcha = mockMvc.perform(get("/auth/captcha"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode data = objectMapper.readTree(captcha.getResponse().getContentAsByteArray()).path("data");
        String key = data.path("captchaKey").asText();
        String raw = stringRedisTemplate.opsForValue().get("captcha:" + key);
        String code = objectMapper.readValue(raw, String.class);
        String body = objectMapper.createObjectNode()
                .put("username", username)
                .put("password", password)
                .put("captchaKey", key)
                .put("captchaCode", code)
                .toString();
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private JsonNode expire(String ticket, String newPassword) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/password/expire")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode()
                                .put("ticket", ticket)
                                .put("newPassword", newPassword)
                                .toString()))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private void assertNotEquals200(JsonNode body) {
        assertTrue(body.path("code").asInt() != 200);
    }
}
