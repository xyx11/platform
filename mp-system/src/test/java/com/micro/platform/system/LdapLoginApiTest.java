package com.micro.platform.system;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unboundid.ldap.listener.InMemoryDirectoryServer;
import com.unboundid.ldap.listener.InMemoryDirectoryServerConfig;
import org.junit.jupiter.api.AfterAll;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * LDAP 登录端到端：预开户用户、自动开户、本地兜底、错误密码。
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class LdapLoginApiTest {

    private static final InMemoryDirectoryServer LDAP = startLdap();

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
        registry.add("auth.ldap.enabled", () -> true);
        registry.add("auth.ldap.url", () -> "ldap://127.0.0.1:" + LDAP.getListenPort());
        registry.add("auth.ldap.base-dn", () -> "ou=people,dc=example,dc=com");
        registry.add("auth.ldap.user-search-filter", () -> "(uid={0})");
        registry.add("auth.ldap.bind-dn", () -> "cn=admin,dc=example,dc=com");
        registry.add("auth.ldap.bind-password", () -> "admin");
        registry.add("auth.ldap.display-name-attribute", () -> "cn");
        registry.add("auth.ldap.email-attribute", () -> "mail");
        registry.add("auth.ldap.member-of-attribute", () -> "businessCategory");
        registry.add("auth.ldap.group-role-map", () ->
                "cn=managers,ou=groups,dc=example,dc=com=maintenance_manager");
        registry.add("auth.ldap.auto-provision", () -> true);
        registry.add("auth.ldap.default-role-code", () -> "technician");
        registry.add("auth.ldap.local-fallback", () -> true);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterAll
    static void stopLdap() {
        LDAP.shutDown(true);
    }

    @Test
    void ldapLoginSucceedsForPreProvisionedUser() throws Exception {
        createLocalUser("ldap-alice", "Alice Local");

        JsonNode login = login("ldap-alice", "ldap-secret");

        assertEquals(200, login.path("code").asInt());
        assertEquals("ldap", login.path("data").path("authSource").asText());
        assertTrue(!login.path("data").path("accessToken").asText().isBlank());
    }

    @Test
    void wrongLdapPasswordFallsBackToLocalPassword() throws Exception {
        createLocalUser("ldap-alice", "Alice Local");

        JsonNode login = login("ldap-alice", "admin123");

        assertEquals(200, login.path("code").asInt());
        assertEquals("local-fallback", login.path("data").path("authSource").asText());
    }

    @Test
    void unknownLdapUserIsAutoProvisionedWithDefaultRole() throws Exception {
        JsonNode login = login("ldap-bob", "bob-secret");

        assertEquals(200, login.path("code").asInt());
        assertEquals("ldap", login.path("data").path("authSource").asText());

        Long userId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM sys_user WHERE username = 'ldap-bob' AND deleted = 0", Long.class);
        assertEquals("Bob LDAP", jdbcTemplate.queryForObject(
                "SELECT nickname FROM sys_user WHERE user_id = ?", String.class, userId));
        assertEquals("bob@example.com", jdbcTemplate.queryForObject(
                "SELECT email FROM sys_user WHERE user_id = ?", String.class, userId));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user_role ur INNER JOIN sys_role r ON ur.role_id = r.role_id " +
                        "WHERE ur.user_id = ? AND r.role_code = 'maintenance_manager'", Integer.class, userId));
    }

    @Test
    void wrongLdapPasswordWithoutLocalFallbackFails() throws Exception {
        JsonNode login = login("ldap-carol", "wrong-password");

        assertNotEquals(200, login.path("code").asInt());
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE username = 'ldap-carol'", Integer.class));
    }

    private void createLocalUser(String username, String nickname) {
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        jdbcTemplate.update("INSERT INTO sys_user (user_id, username, password, nickname, status, " +
                        "create_time, deleted) VALUES (?, ?, ?, ?, 1, NOW(), 0) " +
                        "ON DUPLICATE KEY UPDATE password = VALUES(password), nickname = VALUES(nickname)",
                9201L, username, passwordHash, nickname);
        jdbcTemplate.update("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (9201, 11)");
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

    private static InMemoryDirectoryServer startLdap() {
        try {
            InMemoryDirectoryServerConfig config = new InMemoryDirectoryServerConfig("dc=example,dc=com");
            config.addAdditionalBindCredentials("cn=admin,dc=example,dc=com", "admin");
            InMemoryDirectoryServer server = new InMemoryDirectoryServer(config);
            server.startListening();
            server.add("dn: dc=example,dc=com",
                    "objectClass: top", "objectClass: domain", "dc: example");
            server.add("dn: ou=people,dc=example,dc=com",
                    "objectClass: top", "objectClass: organizationalUnit", "ou: people");
            server.add("dn: uid=ldap-alice,ou=people,dc=example,dc=com",
                    "objectClass: top", "objectClass: person", "objectClass: organizationalPerson",
                    "objectClass: inetOrgPerson", "uid: ldap-alice", "cn: Alice LDAP", "sn: A",
                    "mail: alice@example.com", "userPassword: ldap-secret");
            server.add("dn: uid=ldap-bob,ou=people,dc=example,dc=com",
                    "objectClass: top", "objectClass: person", "objectClass: organizationalPerson",
                    "objectClass: inetOrgPerson", "uid: ldap-bob", "cn: Bob LDAP", "sn: B",
                    "mail: bob@example.com", "userPassword: bob-secret",
                    "businessCategory: cn=managers,ou=groups,dc=example,dc=com");
            server.add("dn: uid=ldap-carol,ou=people,dc=example,dc=com",
                    "objectClass: top", "objectClass: person", "objectClass: organizationalPerson",
                    "objectClass: inetOrgPerson", "uid: ldap-carol", "cn: Carol LDAP", "sn: C",
                    "mail: carol@example.com", "userPassword: carol-secret");
            return server;
        } catch (Exception e) {
            throw new IllegalStateException("无法启动测试 LDAP", e);
        }
    }
}
