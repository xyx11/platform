package com.micro.platform.system;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 登录失败锁定：5 次错误后，第 6 次即使密码正确也拒绝。
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class LoginLockoutApiTest {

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
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Test
    void locksAfterFiveFailures() throws Exception {
        for (int i = 0; i < 5; i++) {
            JsonNode response = login("admin", "wrong-password");
            assertEquals(400, response.path("code").asInt(), "failure " + (i + 1));
        }

        JsonNode locked = login("admin", "admin123");
        assertEquals(429, locked.path("code").asInt());
        assertTrue(locked.path("message").asText().contains("登录失败次数过多"));
    }

    private JsonNode login(String username, String password) throws Exception {
        MvcResult captcha = mockMvc.perform(get("/auth/captcha"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode captchaData = objectMapper.readTree(captcha.getResponse().getContentAsByteArray()).path("data");
        String captchaKey = captchaData.path("captchaKey").asText();
        String raw = stringRedisTemplate.opsForValue().get("captcha:" + captchaKey);
        String captchaCode = objectMapper.readValue(raw, String.class);

        String body = objectMapper.createObjectNode()
                .put("username", username)
                .put("password", password)
                .put("captchaKey", captchaKey)
                .put("captchaCode", captchaCode)
                .toString();
        MvcResult login = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(login.getResponse().getContentAsByteArray());
    }
}
