package com.micro.platform.system;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.micro.platform.auth.mfa.MfaService;
import com.micro.platform.auth.mfa.MfaSetup;
import com.micro.platform.auth.mfa.Totp;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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

import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MFA 两阶段登录：第一因素返回 ticket，验证码通过后签发 token。
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class MfaLoginApiTest {

    private static final String MFA_KEY = Base64.getEncoder().encodeToString(new byte[32]);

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
        registry.add("auth.mfa.secret-key", () -> MFA_KEY);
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
    private MfaService mfaService;

    @Test
    void mfaLoginRequiresCodeAndIssuesTokens() throws Exception {
        long userId = createUser();
        MfaSetup setup = mfaService.setup(userId, "mfa-user");
        String code = Totp.generate(setup.secret(), Instant.now(), 6, 30);
        java.util.List<String> recoveryCodes = mfaService.enable(userId, code);
        assertEquals(8, recoveryCodes.size());

        JsonNode first = login("mfa-user", "admin123");
        assertEquals(200, first.path("code").asInt());
        assertTrue(first.path("data").path("mfaRequired").asBoolean());
        assertFalse(first.path("data").path("mfaTicket").asText().isBlank());
        assertTrue(first.path("data").path("accessToken").isMissingNode()
                || first.path("data").path("accessToken").isNull());

        String ticket = first.path("data").path("mfaTicket").asText();
        JsonNode wrong = verify(ticket, "000000");
        assertNotEquals(200, wrong.path("code").asInt());

        JsonNode second = login("mfa-user", "admin123");
        String ticket2 = second.path("data").path("mfaTicket").asText();
        String code2 = Totp.generate(setup.secret(), Instant.now(), 6, 30);
        JsonNode verified = verify(ticket2, code2);
        assertEquals(200, verified.path("code").asInt());
        assertFalse(verified.path("data").path("accessToken").asText().isBlank());

        // 恢复码可登录一次；重复使用失败
        JsonNode third = login("mfa-user", "admin123");
        JsonNode recoveryLogin = verify(third.path("data").path("mfaTicket").asText(), recoveryCodes.get(0));
        assertEquals(200, recoveryLogin.path("code").asInt());

        JsonNode fourth = login("mfa-user", "admin123");
        JsonNode reused = verify(fourth.path("data").path("mfaTicket").asText(), recoveryCodes.get(0));
        assertNotEquals(200, reused.path("code").asInt());
    }

    private long createUser() {
        String hash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        jdbcTemplate.update("INSERT INTO sys_user (user_id, username, password, nickname, status, " +
                        "create_time, deleted) VALUES (9401, 'mfa-user', ?, 'MFA User', 1, NOW(), 0) " +
                        "ON DUPLICATE KEY UPDATE password = VALUES(password)",
                hash);
        jdbcTemplate.update("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (9401, 11)");
        return 9401L;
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
        MvcResult login = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(login.getResponse().getContentAsByteArray());
    }

    private JsonNode verify(String ticket, String code) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/mfa/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode()
                                .put("ticket", ticket)
                                .put("code", code)
                                .toString()))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }
}
